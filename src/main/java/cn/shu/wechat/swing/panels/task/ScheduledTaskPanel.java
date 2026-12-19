package cn.shu.wechat.swing.panels.task;

import cn.shu.wechat.swing.components.Colors;
import cn.shu.wechat.swing.components.RCButton;
import cn.shu.wechat.swing.components.RCSwitch;
import cn.shu.wechat.swing.frames.MainFrame;
import cn.shu.wechat.swing.frames.ScheduledTaskEditDialog;
import cn.shu.wechat.swing.frames.ScheduledTaskLogDialog;
import cn.shu.wechat.swing.panels.ParentAvailablePanel;
import cn.shu.wechat.task.schedule.JobOption;
import cn.shu.wechat.task.schedule.JobParamSpec;
import cn.shu.wechat.task.schedule.JobParamType;
import cn.shu.wechat.task.schedule.ScheduledTaskService;
import cn.shu.wechat.task.schedule.ScheduledTaskView;
import cn.shu.wechat.utils.ExecutorServiceUtil;
import cn.shu.wechat.utils.FontUtil;
import cn.shu.wechat.utils.SpringContextHolder;
import lombok.Getter;
import lombok.extern.log4j.Log4j2;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.border.MatteBorder;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.image.BufferedImage;
import java.util.List;

/**
 * 定时任务管理页面。
 * 展示项目中通过 {@code @WechatJob} 注解声明的任务，支持查询、新建、编辑、启停、立即执行与移除。
 *
 * @author 舒新胜
 */
@Log4j2
public class ScheduledTaskPanel extends ParentAvailablePanel {

    @Getter
    private static ScheduledTaskPanel context;

    private static final Color PAGE_BACKGROUND = Colors.WINDOW_BACKGROUND;
    private static final Color CARD_BORDER = new Color(237, 237, 237);
    private static final Color TEXT_SECONDARY = new Color(153, 153, 153);
    private static final Color TEXT_TERTIARY = new Color(178, 178, 178);
    private static final Color CHIP_GREEN_BACKGROUND = new Color(234, 247, 236);
    private static final Color CHIP_GRAY_BACKGROUND = new Color(243, 243, 243);
    private static final Color DIVIDER = new Color(238, 238, 238);

    private static final String CARD_LIST = "LIST";
    private static final String CARD_EMPTY = "EMPTY";

    private SearchField searchField;
    private RCButton newTaskButton;
    private JPanel taskListPanel;
    private JScrollPane scrollPane;
    private JPanel bodyPanel;
    private CardLayout bodyLayout;
    private JPanel emptyPanel;
    private JLabel summaryLabel;

    private final Timer searchTimer;

    /**
     * 刷新序号，避免较早发出的查询结果覆盖最新结果
     */
    private int refreshSequence;

    public ScheduledTaskPanel(JPanel parent) {
        super(parent);
        context = this;

        searchTimer = new Timer(260, e -> refreshAsync());
        searchTimer.setRepeats(false);

        initComponents();
        initView();
        setListeners();
        showEmpty("正在加载定时任务...", "请稍候", false);
    }

    private void initComponents() {
        searchField = new SearchField("搜索任务");
        searchField.setPreferredSize(new Dimension(210, 32));

        newTaskButton = new RCButton("＋ 新建任务", Colors.MAIN_COLOR,
                Colors.MAIN_COLOR_DARKER, Colors.MAIN_COLOR_DARKER);
        newTaskButton.setFont(FontUtil.getDefaultFont(14));
        newTaskButton.setPreferredSize(new Dimension(120, 34));

        taskListPanel = new VerticalListPanel();
        taskListPanel.setBorder(new EmptyBorder(18, 22, 18, 22));

        scrollPane = new JScrollPane(taskListPanel);
        scrollPane.setBorder(null);
        scrollPane.setOpaque(false);
        scrollPane.getViewport().setOpaque(false);
        scrollPane.getVerticalScrollBar().setUnitIncrement(16);
        scrollPane.setHorizontalScrollBarPolicy(ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);

        emptyPanel = new JPanel(new GridBagLayout());
        emptyPanel.setBackground(PAGE_BACKGROUND);

        summaryLabel = new JLabel("正在加载任务...");
        summaryLabel.setFont(FontUtil.getDefaultFont(13));
        summaryLabel.setForeground(TEXT_SECONDARY);
    }

    private void initView() {
        setLayout(new BorderLayout());
        setBackground(PAGE_BACKGROUND);

        bodyLayout = new CardLayout();
        bodyPanel = new JPanel(bodyLayout);
        bodyPanel.setBackground(PAGE_BACKGROUND);
        bodyPanel.add(scrollPane, CARD_LIST);
        bodyPanel.add(emptyPanel, CARD_EMPTY);

        add(createHeader(), BorderLayout.NORTH);
        add(bodyPanel, BorderLayout.CENTER);
        add(createFooter(), BorderLayout.SOUTH);
    }

    private JPanel createHeader() {
        JPanel header = new JPanel(new BorderLayout(16, 0));
        header.setBackground(Color.WHITE);
        header.setBorder(new javax.swing.border.CompoundBorder(
                new MatteBorder(0, 0, 1, 0, DIVIDER),
                new EmptyBorder(14, 22, 14, 22)));

        JPanel titlePanel = new JPanel();
        titlePanel.setLayout(new BoxLayout(titlePanel, BoxLayout.Y_AXIS));
        titlePanel.setOpaque(false);

        JLabel title = new JLabel("定时任务");
        title.setFont(FontUtil.getDefaultFont(18, Font.BOLD));
        title.setForeground(Colors.DARKER);
        title.setAlignmentX(Component.LEFT_ALIGNMENT);

        JLabel subtitle = new JLabel("让重复的工作自动完成");
        subtitle.setFont(FontUtil.getDefaultFont(13));
        subtitle.setForeground(TEXT_SECONDARY);
        subtitle.setAlignmentX(Component.LEFT_ALIGNMENT);

        titlePanel.add(title);
        titlePanel.add(Box.createVerticalStrut(4));
        titlePanel.add(subtitle);

        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        actions.setOpaque(false);
        actions.add(searchField);
        actions.add(newTaskButton);

        header.add(titlePanel, BorderLayout.WEST);
        header.add(actions, BorderLayout.EAST);
        return header;
    }

    private JPanel createFooter() {
        JPanel footer = new JPanel(new BorderLayout());
        footer.setBackground(Color.WHITE);
        footer.setBorder(new javax.swing.border.CompoundBorder(
                new MatteBorder(1, 0, 0, 0, DIVIDER),
                new EmptyBorder(9, 22, 9, 22)));

        JLabel hint = new JLabel("任务逻辑通过项目中带 @WechatJob 注解的类实现");
        hint.setFont(FontUtil.getDefaultFont(13));
        hint.setForeground(TEXT_TERTIARY);

        footer.add(summaryLabel, BorderLayout.WEST);
        footer.add(hint, BorderLayout.EAST);
        return footer;
    }

    private void setListeners() {
        newTaskButton.addActionListener(e -> openCreateDialog());

        searchField.getDocument().addDocumentListener(new DocumentListener() {
            @Override
            public void insertUpdate(DocumentEvent e) {
                searchTimer.restart();
            }

            @Override
            public void removeUpdate(DocumentEvent e) {
                searchTimer.restart();
            }

            @Override
            public void changedUpdate(DocumentEvent e) {
                searchTimer.restart();
            }
        });
    }

    /**
     * 页面显示时刷新数据
     */
    public void onShow() {
        refreshAsync();
    }

    /**
     * 异步加载任务列表
     */
    public void refreshAsync() {
        int sequence = ++refreshSequence;
        String keyword = searchField.getText();
        SwingWorker<List<ScheduledTaskView>, Void> worker = new SwingWorker<>() {
            @Override
            protected List<ScheduledTaskView> doInBackground() {
                return service().listTasks(keyword);
            }

            @Override
            protected void done() {
                if (sequence != refreshSequence) {
                    return;
                }
                try {
                    renderTasks(get(), keyword);
                } catch (Exception e) {
                    log.error("加载定时任务失败", e);
                    summaryLabel.setText("任务加载失败");
                    showEmpty("加载定时任务失败", rootMessage(e), true);
                }
            }
        };
        worker.execute();
    }

    private void renderTasks(List<ScheduledTaskView> tasks, String keyword) {
        taskListPanel.removeAll();

        if (tasks.isEmpty()) {
            boolean filtering = keyword != null && !keyword.trim().isEmpty();
            summaryLabel.setText(filtering ? "没有找到匹配的任务" : "共 0 个任务 · 已启用 0 个");
            if (filtering) {
                showEmpty("没有找到相关任务", "试试其他关键字", false);
            } else {
                showEmpty("暂无定时任务", "在项目中新增带 @WechatJob 注解的类后，点击新建任务添加调度", true);
            }
            return;
        }

        long enabledCount = tasks.stream().filter(ScheduledTaskView::isEnabled).count();
        summaryLabel.setText("共 " + tasks.size() + " 个任务 · 已启用 " + enabledCount + " 个");

        for (int i = 0; i < tasks.size(); i++) {
            taskListPanel.add(createTaskCard(tasks.get(i)));
            if (i < tasks.size() - 1) {
                taskListPanel.add(Box.createVerticalStrut(10));
            }
        }

        bodyLayout.show(bodyPanel, CARD_LIST);
        taskListPanel.revalidate();
        taskListPanel.repaint();
        SwingUtilities.invokeLater(() -> scrollPane.getVerticalScrollBar().setValue(0));
    }

    private JPanel createTaskCard(ScheduledTaskView task) {
        RoundedPanel card = new RoundedPanel(12, Color.WHITE, CARD_BORDER);
        card.setLayout(new BorderLayout(16, 0));
        card.setBorder(new EmptyBorder(18, 20, 18, 20));
        card.setAlignmentX(Component.LEFT_ALIGNMENT);
        card.setPreferredSize(new Dimension(600, 162));
        card.setMaximumSize(new Dimension(Integer.MAX_VALUE, 162));

        JLabel iconLabel = new JLabel(createTaskIcon(task.isEnabled() ? Colors.MAIN_COLOR : new Color(178, 178, 178), 48, true));
        card.add(iconLabel, BorderLayout.WEST);

        card.add(createTaskInfo(task), BorderLayout.CENTER);
        card.add(createTaskActions(task), BorderLayout.EAST);
        return card;
    }

    private JPanel createTaskInfo(ScheduledTaskView task) {
        JPanel info = new JPanel();
        info.setLayout(new BoxLayout(info, BoxLayout.Y_AXIS));
        info.setOpaque(false);

        JPanel titleRow = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        titleRow.setOpaque(false);
        titleRow.setAlignmentX(Component.LEFT_ALIGNMENT);

        JLabel name = new JLabel(task.getTaskName());
        name.setFont(FontUtil.getDefaultFont(17, Font.BOLD));
        name.setForeground(Colors.DARKER);

        // 同一个任务可以有多份配置，用配置编号区分，避免同名任务看起来一模一样
        JLabel idChip = new Chip("配置 #" + task.getId(), TEXT_SECONDARY, CHIP_GRAY_BACKGROUND);
        JLabel cronChip = new Chip("cron  " + task.getCron(), Colors.MAIN_COLOR_DARKER, CHIP_GREEN_BACKGROUND);
        JLabel statusChip = task.isEnabled()
                ? new Chip("已启用", Colors.MAIN_COLOR_DARKER, CHIP_GREEN_BACKGROUND)
                : new Chip("已停用", TEXT_SECONDARY, CHIP_GRAY_BACKGROUND);

        titleRow.add(name);
        titleRow.add(idChip);
        titleRow.add(cronChip);
        titleRow.add(statusChip);

        String description = task.getDescription() == null || task.getDescription().isBlank()
                ? "暂无任务描述" : task.getDescription();
        JLabel descLabel = new JLabel(description);
        descLabel.setFont(FontUtil.getDefaultFont(14));
        descLabel.setForeground(TEXT_SECONDARY);
        descLabel.setAlignmentX(Component.LEFT_ALIGNMENT);
        descLabel.setToolTipText(description);

        // 参数单独一行展示，同名任务的差异一眼可见
        String paramSummary = formatParams(task);
        boolean hasParams = !paramSummary.isEmpty();
        JLabel paramLabel = new JLabel(hasParams ? paramSummary : "无任务参数");
        paramLabel.setFont(FontUtil.getDefaultFont(13));
        paramLabel.setForeground(hasParams ? new Color(110, 110, 110) : TEXT_TERTIARY);
        paramLabel.setAlignmentX(Component.LEFT_ALIGNMENT);
        paramLabel.setToolTipText(hasParams ? "任务参数：" + formatFullParams(task) : "该任务没有声明参数");

        String nextText = task.isEnabled()
                ? "下次执行 " + (task.getNextFireTime() == null ? "--" : task.getNextFireTime())
                : "调度已暂停";
        JLabel nextLabel = new JLabel(nextText);
        nextLabel.setFont(FontUtil.getDefaultFont(13));
        nextLabel.setForeground(TEXT_TERTIARY);
        nextLabel.setAlignmentX(Component.LEFT_ALIGNMENT);

        boolean success = "SUCCESS".equals(task.getLastRunStatus());
        JLabel lastLabel = new JLabel(task.getLastRunTime() == null
                ? "上次执行 暂无记录"
                : "上次执行 " + task.getLastRunTime() + (success ? " 成功" : " 失败"));
        lastLabel.setFont(FontUtil.getDefaultFont(13));
        lastLabel.setForeground(task.getLastRunTime() == null ? TEXT_TERTIARY
                : success ? Colors.MAIN_COLOR_DARKER : Colors.RED);
        lastLabel.setAlignmentX(Component.LEFT_ALIGNMENT);
        if (task.getLastRunMessage() != null && !task.getLastRunMessage().isBlank()) {
            lastLabel.setToolTipText(task.getLastRunMessage());
        }

        info.add(titleRow);
        info.add(Box.createVerticalStrut(6));
        info.add(descLabel);
        info.add(Box.createVerticalStrut(4));
        info.add(paramLabel);
        info.add(Box.createVerticalStrut(6));
        info.add(nextLabel);
        info.add(Box.createVerticalStrut(3));
        info.add(lastLabel);
        return info;
    }

    /**
     * 任务参数摘要（参数值过长时截断），无参数时返回空串
     */
    private String formatParams(ScheduledTaskView task) {
        return buildParamSummary(task, true);
    }

    /**
     * 完整任务参数摘要，用于鼠标悬停提示
     */
    private String formatFullParams(ScheduledTaskView task) {
        return buildParamSummary(task, false);
    }

    private String buildParamSummary(ScheduledTaskView task, boolean abbreviate) {
        List<String> params = task.getParams();
        if (params == null || params.isEmpty()) {
            return "";
        }
        List<JobParamSpec> specs = service().getJobParams(task.getBeanName());
        StringBuilder summary = new StringBuilder();
        for (int i = 0; i < params.size(); i++) {
            if (i > 0) {
                summary.append(" ｜ ");
            }
            JobParamSpec spec = i < specs.size() ? specs.get(i) : null;
            if (spec != null) {
                summary.append(spec.name()).append("：");
            }
            String value = formatParamValue(spec, params.get(i));
            if (abbreviate && value.length() > 26) {
                value = value.substring(0, 26) + "…";
            }
            summary.append(value);
        }
        return summary.toString();
    }

    /**
     * 按参数类型格式化展示值：开关显示开 / 关，多行文本合并为一行
     */
    private String formatParamValue(JobParamSpec spec, String value) {
        if (value == null) {
            return "";
        }
        if (spec != null && spec.type() == JobParamType.SWITCH) {
            return Boolean.parseBoolean(value) ? "开" : "关";
        }
        return value.replaceAll("\\s+", " ").trim();
    }

    private JPanel createTaskActions(ScheduledTaskView task) {
        JPanel actions = new JPanel();
        actions.setLayout(new BoxLayout(actions, BoxLayout.Y_AXIS));
        actions.setOpaque(false);

        RCSwitch toggle = new RCSwitch();
        toggle.setSelected(task.isEnabled());
        toggle.setToolTipText(task.isEnabled() ? "点击停用该任务" : "点击启用该任务");
        toggle.addActionListener(e -> toggleTask(task, toggle.isSelected(), toggle));

        JPanel switchRow = new JPanel(new FlowLayout(FlowLayout.RIGHT, 0, 0));
        switchRow.setOpaque(false);
        switchRow.setAlignmentX(Component.RIGHT_ALIGNMENT);
        switchRow.add(toggle);

        JButton runButton = new LinkButton("立即执行", Colors.MAIN_COLOR_DARKER);
        runButton.addActionListener(e -> runTaskNow(task, runButton));

        JButton logButton = new LinkButton("执行日志", new Color(90, 90, 90));
        logButton.addActionListener(e -> new ScheduledTaskLogDialog(MainFrame.getContext(), task, this).setVisible(true));

        JButton editButton = new LinkButton("编辑", new Color(90, 90, 90));
        editButton.addActionListener(e -> openEditDialog(task));

        JButton deleteButton = new LinkButton("移除", Colors.RED);
        deleteButton.addActionListener(e -> deleteTask(task));

        JPanel actionRow = new JPanel(new FlowLayout(FlowLayout.RIGHT, 2, 0));
        actionRow.setOpaque(false);
        actionRow.setAlignmentX(Component.RIGHT_ALIGNMENT);
        actionRow.add(runButton);
        actionRow.add(logButton);
        actionRow.add(editButton);
        actionRow.add(deleteButton);

        actions.add(switchRow);
        actions.add(Box.createVerticalStrut(4));
        actions.add(actionRow);
        actions.add(Box.createVerticalGlue());
        return actions;
    }

    private void toggleTask(ScheduledTaskView task, boolean enabled, RCSwitch toggle) {
        toggle.setEnabled(false);
        ExecutorServiceUtil.getGlobalExecutorService().execute(() -> {
            try {
                service().updateTask(task.getId(), task.getCron(), task.getDescription(), enabled, task.getParams());
                SwingUtilities.invokeLater(this::refreshAsync);
            } catch (Exception e) {
                log.error("切换定时任务状态失败", e);
                SwingUtilities.invokeLater(() -> {
                    toggle.setSelected(!enabled);
                    toggle.setEnabled(true);
                    showError(e);
                });
            }
        });
    }

    private void runTaskNow(ScheduledTaskView task, JButton button) {
        button.setEnabled(false);
        String originText = button.getText();
        button.setText("执行中");
        ExecutorServiceUtil.getGlobalExecutorService().execute(() -> {
            try {
                service().runTaskNow(task.getId());
                SwingUtilities.invokeLater(() -> {
                    button.setText(originText);
                    button.setEnabled(true);
                    refreshAsync();
                });
            } catch (Exception e) {
                log.error("执行定时任务失败", e);
                SwingUtilities.invokeLater(() -> {
                    button.setText(originText);
                    button.setEnabled(true);
                    showError(e);
                });
            }
        });
    }

    private void deleteTask(ScheduledTaskView task) {
        int result = JOptionPane.showConfirmDialog(this,
                "移除后将不再自动执行「" + task.getTaskName() + "」，确定继续吗？",
                "移除定时任务", JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE);
        if (result != JOptionPane.YES_OPTION) {
            return;
        }
        ExecutorServiceUtil.getGlobalExecutorService().execute(() -> {
            try {
                service().deleteTask(task.getId());
                SwingUtilities.invokeLater(this::refreshAsync);
            } catch (Exception e) {
                log.error("移除定时任务失败", e);
                SwingUtilities.invokeLater(() -> showError(e));
            }
        });
    }

    private void openCreateDialog() {
        newTaskButton.setEnabled(false);
        ExecutorServiceUtil.getGlobalExecutorService().execute(() -> {
            try {
                List<JobOption> options = service().listAvailableJobs();
                SwingUtilities.invokeLater(() -> {
                    newTaskButton.setEnabled(true);
                    if (options.isEmpty()) {
                        JOptionPane.showMessageDialog(this,
                                "当前没有可添加的注解任务。\n请在项目中新增实现 WechatJobTask 并带 @WechatJob 注解的类，重启应用后再试。",
                                "暂无可用任务", JOptionPane.INFORMATION_MESSAGE);
                        return;
                    }
                    new ScheduledTaskEditDialog(MainFrame.getContext(), options, this::refreshAsync).setVisible(true);
                });
            } catch (Exception e) {
                log.error("加载可用定时任务失败", e);
                SwingUtilities.invokeLater(() -> {
                    newTaskButton.setEnabled(true);
                    showError(e);
                });
            }
        });
    }

    private void openEditDialog(ScheduledTaskView task) {
        new ScheduledTaskEditDialog(MainFrame.getContext(), task, this::refreshAsync).setVisible(true);
    }

    private void showEmpty(String title, String hint, boolean withCreateButton) {
        emptyPanel.removeAll();

        JPanel box = new JPanel();
        box.setLayout(new BoxLayout(box, BoxLayout.Y_AXIS));
        box.setOpaque(false);

        JLabel icon = new JLabel(createTaskIcon(new Color(196, 196, 196), 72, false));
        icon.setAlignmentX(Component.CENTER_ALIGNMENT);

        JLabel titleLabel = new JLabel(title);
        titleLabel.setFont(FontUtil.getDefaultFont(16, Font.BOLD));
        titleLabel.setForeground(new Color(120, 120, 120));
        titleLabel.setAlignmentX(Component.CENTER_ALIGNMENT);

        JLabel hintLabel = new JLabel(hint);
        hintLabel.setFont(FontUtil.getDefaultFont(13));
        hintLabel.setForeground(TEXT_TERTIARY);
        hintLabel.setAlignmentX(Component.CENTER_ALIGNMENT);

        box.add(icon);
        box.add(Box.createVerticalStrut(12));
        box.add(titleLabel);
        box.add(Box.createVerticalStrut(6));
        box.add(hintLabel);

        if (withCreateButton) {
            RCButton createButton = new RCButton("新建任务", Colors.MAIN_COLOR,
                    Colors.MAIN_COLOR_DARKER, Colors.MAIN_COLOR_DARKER);
            createButton.setFont(FontUtil.getDefaultFont(14));
            createButton.setPreferredSize(new Dimension(112, 34));
            createButton.setMaximumSize(new Dimension(112, 34));
            createButton.setAlignmentX(Component.CENTER_ALIGNMENT);
            createButton.addActionListener(e -> openCreateDialog());
            box.add(Box.createVerticalStrut(18));
            box.add(createButton);
        }

        emptyPanel.add(box);
        bodyLayout.show(bodyPanel, CARD_EMPTY);
        emptyPanel.revalidate();
        emptyPanel.repaint();
    }

    private void showError(Exception e) {
        JOptionPane.showMessageDialog(this, rootMessage(e), "操作失败", JOptionPane.ERROR_MESSAGE);
    }

    private String rootMessage(Exception e) {
        Throwable cause = e;
        while (cause.getCause() != null && cause.getCause() != cause) {
            cause = cause.getCause();
        }
        String message = cause.getMessage();
        return message == null || message.isBlank() ? "操作失败，请查看日志" : message;
    }

    private ScheduledTaskService service() {
        return SpringContextHolder.getBean(ScheduledTaskService.class);
    }

    /**
     * 绘制任务图标：圆角底色 + 时钟轮廓，与侧边栏图标风格保持一致
     */
    private ImageIcon createTaskIcon(Color color, int size, boolean withBackground) {
        BufferedImage image = new BufferedImage(size, size, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g2 = image.createGraphics();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

        if (withBackground) {
            g2.setColor(new Color(color.getRed(), color.getGreen(), color.getBlue(), 28));
            g2.fillRoundRect(0, 0, size - 1, size - 1, size / 3, size / 3);
        }

        g2.setColor(color);
        g2.setStroke(new BasicStroke(size / 21f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        int padding = size / 3;
        int diameter = size - padding * 2;
        int centerX = size / 2;
        int centerY = size / 2;
        g2.drawOval(centerX - diameter / 2, centerY - diameter / 2, diameter, diameter);
        g2.drawLine(centerX, centerY, centerX, centerY - diameter / 2 + size / 10);
        g2.drawLine(centerX, centerY, centerX + diameter / 2 - size / 8, centerY + size / 14);
        g2.dispose();
        return new ImageIcon(image);
    }

    /**
     * 带占位提示与放大镜图标的搜索框
     */
    private static class SearchField extends JTextField {
        private final String placeholder;

        SearchField(String placeholder) {
            this.placeholder = placeholder;
            setOpaque(false);
            setFont(FontUtil.getDefaultFont(13));
            setForeground(Colors.DARKER);
            setCaretColor(Color.GRAY);
            setBorder(new EmptyBorder(0, 30, 0, 10));
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(new Color(244, 244, 244));
            g2.fillRoundRect(0, 0, getWidth() - 1, getHeight() - 1, getHeight(), getHeight());

            g2.setColor(new Color(168, 168, 168));
            g2.setStroke(new BasicStroke(1.5f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            int iconY = getHeight() / 2 - 5;
            g2.drawOval(10, iconY, 8, 8);
            g2.drawLine(17, iconY + 7, 21, iconY + 11);
            g2.dispose();

            super.paintComponent(g);

            if (getText().isEmpty()) {
                Graphics2D placeholderGraphics = (Graphics2D) g.create();
                placeholderGraphics.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING,
                        RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
                placeholderGraphics.setFont(FontUtil.getDefaultFont(13));
                placeholderGraphics.setColor(new Color(178, 178, 178));
                FontMetrics metrics = placeholderGraphics.getFontMetrics();
                int textY = (getHeight() - metrics.getHeight()) / 2 + metrics.getAscent();
                placeholderGraphics.drawString(placeholder, 30, textY);
                placeholderGraphics.dispose();
            }
        }
    }

    /**
     * 纵向列表容器，宽度跟随滚动视口，保证卡片始终占满可用宽度
     */
    private static class VerticalListPanel extends JPanel implements Scrollable {

        VerticalListPanel() {
            setLayout(new BoxLayout(this, BoxLayout.Y_AXIS));
            setOpaque(false);
        }

        @Override
        public Dimension getPreferredScrollableViewportSize() {
            return getPreferredSize();
        }

        @Override
        public int getScrollableUnitIncrement(Rectangle visibleRect, int orientation, int direction) {
            return 16;
        }

        @Override
        public int getScrollableBlockIncrement(Rectangle visibleRect, int orientation, int direction) {
            return Math.max(visibleRect.height - 40, 16);
        }

        @Override
        public boolean getScrollableTracksViewportWidth() {
            return true;
        }

        @Override
        public boolean getScrollableTracksViewportHeight() {
            return false;
        }
    }

    /**
     * 圆角卡片容器
     */
    private static class RoundedPanel extends JPanel {
        private final int arc;
        private final Color fillColor;
        private final Color borderColor;

        RoundedPanel(int arc, Color fillColor, Color borderColor) {
            this.arc = arc;
            this.fillColor = fillColor;
            this.borderColor = borderColor;
            setOpaque(false);
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(fillColor);
            g2.fillRoundRect(0, 0, getWidth() - 1, getHeight() - 1, arc, arc);
            g2.setColor(borderColor);
            g2.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, arc, arc);
            g2.dispose();
            super.paintComponent(g);
        }
    }

    /**
     * 圆角小标签
     */
    private static class Chip extends JLabel {
        private final Color backgroundColor;

        Chip(String text, Color foreground, Color backgroundColor) {
            super(text);
            this.backgroundColor = backgroundColor;
            setOpaque(false);
            setFont(FontUtil.getDefaultFont(13));
            setForeground(foreground);
            setBorder(new EmptyBorder(3, 9, 3, 9));
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(backgroundColor);
            g2.fillRoundRect(0, 0, getWidth(), getHeight(), getHeight(), getHeight());
            g2.dispose();
            super.paintComponent(g);
        }
    }

    /**
     * 无边框文字按钮，悬停时显示浅灰背景
     */
    private static class LinkButton extends JButton {
        private boolean hover;

        LinkButton(String text, Color foreground) {
            super(text);
            setFont(FontUtil.getDefaultFont(14));
            setForeground(foreground);
            setContentAreaFilled(false);
            setBorderPainted(false);
            setFocusPainted(false);
            setOpaque(false);
            setBorder(new EmptyBorder(5, 9, 5, 9));
            setCursor(new Cursor(Cursor.HAND_CURSOR));
            addMouseListener(new MouseAdapter() {
                @Override
                public void mouseEntered(MouseEvent e) {
                    hover = true;
                    repaint();
                }

                @Override
                public void mouseExited(MouseEvent e) {
                    hover = false;
                    repaint();
                }
            });
        }

        @Override
        protected void paintComponent(Graphics g) {
            if (hover && isEnabled()) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(new Color(0, 0, 0, 12));
                g2.fillRoundRect(0, 0, getWidth(), getHeight(), 8, 8);
                g2.dispose();
            }
            super.paintComponent(g);
        }
    }
}
