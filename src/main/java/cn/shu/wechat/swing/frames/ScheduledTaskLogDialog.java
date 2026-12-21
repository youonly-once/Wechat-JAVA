package cn.shu.wechat.swing.frames;

import cn.shu.wechat.swing.components.Colors;
import cn.shu.wechat.swing.components.RCButton;
import cn.shu.wechat.task.schedule.ScheduledTaskLog;
import cn.shu.wechat.task.schedule.ScheduledTaskLogPage;
import cn.shu.wechat.task.schedule.ScheduledTaskService;
import cn.shu.wechat.task.schedule.ScheduledTaskView;
import cn.shu.wechat.utils.ExecutorServiceUtil;
import cn.shu.wechat.utils.FontUtil;
import cn.shu.wechat.utils.SpringContextHolder;
import lombok.extern.log4j.Log4j2;

import javax.swing.*;
import javax.swing.border.CompoundBorder;
import javax.swing.border.EmptyBorder;
import javax.swing.border.LineBorder;
import javax.swing.border.MatteBorder;
import java.awt.*;
import java.awt.event.KeyEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;

/**
 * 定时任务执行日志对话框。
 * 分页展示 QUARTZ_JOB_LOG 中该任务的执行记录，双击任意一行查看结果说明与异常堆栈。
 *
 * @author 舒新胜
 */
@Log4j2
public class ScheduledTaskLogDialog extends JDialog {

    private static final int DIALOG_WIDTH = 800;

    private static final int DIALOG_HEIGHT = 560;

    private static final int PAGE_SIZE = 20;

    private static final Color TEXT_SECONDARY = Colors.TEXT_SECONDARY;
    private static final Color TEXT_TERTIARY = Colors.TEXT_SECONDARY;
    private static final Color DIVIDER = Colors.LIGHT_GRAY;
    private static final Color CHIP_GREEN_BACKGROUND = new Color(234, 247, 236);
    private static final Color CHIP_RED_BACKGROUND = new Color(253, 236, 236);
    private static final Color CHIP_ORANGE_BACKGROUND = new Color(255, 247, 230);
    private static final Color RUNNING_COLOR = new Color(196, 126, 0);

    private final ScheduledTaskView task;

    private final ScheduledTaskService service;

    private final SimpleDateFormat timeFormat = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss");

    private final ListPanel listPanel = new ListPanel();

    private final JLabel totalLabel = new JLabel("共 0 条记录");

    private final JLabel pageLabel = new JLabel("第 1/1 页");

    private final RCButton previousButton = new RCButton("上一页", Colors.MAIN_COLOR,
            Colors.MAIN_COLOR_DARKER, Colors.MAIN_COLOR_DARKER);

    private final RCButton nextButton = new RCButton("下一页", Colors.MAIN_COLOR,
            Colors.MAIN_COLOR_DARKER, Colors.MAIN_COLOR_DARKER);

    private JScrollPane scrollPane;

    private int page = 1;

    private int totalPages = 1;

    public ScheduledTaskLogDialog(Frame owner, ScheduledTaskView task, Component anchor) {
        super(owner, true);
        this.task = task;
        this.service = SpringContextHolder.getBean(ScheduledTaskService.class);

        setTitle("执行日志 - " + task.getTaskName());
        setUndecorated(true);
        setResizable(false);
        setSize(DIALOG_WIDTH, DIALOG_HEIGHT);
        centerOnComponent(anchor, owner);
        getRootPane().setBorder(new LineBorder(Colors.DIALOG_BORDER));
        getContentPane().setBackground(Colors.CARD_BACKGROUND);
        setLayout(new BorderLayout());

        add(createHeader(), BorderLayout.NORTH);
        add(createBody(), BorderLayout.CENTER);
        add(createFooter(), BorderLayout.SOUTH);

        getRootPane().registerKeyboardAction(e -> dispose(),
                KeyStroke.getKeyStroke(KeyEvent.VK_ESCAPE, 0), JComponent.WHEN_IN_FOCUSED_WINDOW);

        loadPage(1);
    }

    /**
     * 以定时任务页面为锚点水平、垂直居中显示，并限制在该页面范围内
     */
    private void centerOnComponent(Component anchor, Frame owner) {
        if (anchor == null || !anchor.isShowing()) {
            setLocationRelativeTo(anchor != null ? anchor : owner);
            return;
        }
        Rectangle bounds = new Rectangle(anchor.getLocationOnScreen(), anchor.getSize());
        int posX = bounds.x + (bounds.width - DIALOG_WIDTH) / 2;
        int posY = bounds.y + (bounds.height - DIALOG_HEIGHT) / 2;
        posX = Math.max(bounds.x, Math.min(posX, bounds.x + bounds.width - DIALOG_WIDTH));
        posY = Math.max(bounds.y, Math.min(posY, bounds.y + bounds.height - DIALOG_HEIGHT));
        setLocation(posX, posY);
    }

    private JPanel createHeader() {
        JPanel header = new JPanel(new BorderLayout());
        header.setBackground(Colors.CARD_BACKGROUND);
        header.setBorder(new CompoundBorder(
                new MatteBorder(0, 0, 1, 0, DIVIDER),
                new EmptyBorder(16, 22, 14, 18)));

        JPanel titlePanel = new JPanel();
        titlePanel.setLayout(new BoxLayout(titlePanel, BoxLayout.Y_AXIS));
        titlePanel.setOpaque(false);

        JLabel title = new JLabel("执行日志");
        title.setFont(FontUtil.getDefaultFont(18, Font.BOLD));
        title.setForeground(Colors.DARKER);
        title.setAlignmentX(Component.LEFT_ALIGNMENT);

        JLabel subtitle = new JLabel(task.getTaskName() + "  ·  配置 #" + task.getId() + "  ·  " + task.getBeanName());
        subtitle.setFont(FontUtil.getDefaultFont(15));
        subtitle.setForeground(TEXT_TERTIARY);
        subtitle.setAlignmentX(Component.LEFT_ALIGNMENT);

        titlePanel.add(title);
        titlePanel.add(Box.createVerticalStrut(3));
        titlePanel.add(subtitle);

        JLabel closeLabel = new JLabel("×");
        closeLabel.setFont(FontUtil.getDefaultFont(20));
        closeLabel.setForeground(TEXT_TERTIARY);
        closeLabel.setCursor(new Cursor(Cursor.HAND_CURSOR));
        closeLabel.setBorder(new EmptyBorder(0, 8, 0, 4));
        closeLabel.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                dispose();
            }

            @Override
            public void mouseEntered(MouseEvent e) {
                closeLabel.setForeground(new Color(120, 120, 120));
            }

            @Override
            public void mouseExited(MouseEvent e) {
                closeLabel.setForeground(TEXT_TERTIARY);
            }
        });

        header.add(titlePanel, BorderLayout.WEST);
        header.add(closeLabel, BorderLayout.EAST);
        return header;
    }

    private JPanel createBody() {
        scrollPane = new JScrollPane(listPanel);
        scrollPane.setBorder(new EmptyBorder(0, 0, 0, 0));
        scrollPane.setBackground(Colors.CARD_BACKGROUND);
        scrollPane.getViewport().setBackground(Colors.CARD_BACKGROUND);
        scrollPane.getVerticalScrollBar().setUnitIncrement(16);

        JPanel body = new JPanel(new BorderLayout());
        body.setBackground(Colors.CARD_BACKGROUND);
        body.setBorder(new EmptyBorder(6, 22, 4, 22));
        body.add(scrollPane, BorderLayout.CENTER);
        return body;
    }

    private JPanel createFooter() {
        JPanel footer = new JPanel(new BorderLayout());
        footer.setBackground(Colors.CARD_BACKGROUND);
        footer.setBorder(new CompoundBorder(
                new MatteBorder(1, 0, 0, 0, DIVIDER),
                new EmptyBorder(10, 22, 12, 22)));

        totalLabel.setFont(FontUtil.getDefaultFont(15));
        totalLabel.setForeground(TEXT_SECONDARY);

        pageLabel.setFont(FontUtil.getDefaultFont(15));
        pageLabel.setForeground(TEXT_SECONDARY);
        pageLabel.setBorder(new EmptyBorder(0, 4, 0, 4));

        previousButton.setFont(FontUtil.getDefaultFont(15));
        previousButton.setPreferredSize(new Dimension(78, 32));
        previousButton.addActionListener(e -> loadPage(page - 1));

        nextButton.setFont(FontUtil.getDefaultFont(15));
        nextButton.setPreferredSize(new Dimension(78, 32));
        nextButton.addActionListener(e -> loadPage(page + 1));

        JPanel pager = new JPanel(new FlowLayout(FlowLayout.RIGHT, 6, 0));
        pager.setOpaque(false);
        pager.add(previousButton);
        pager.add(pageLabel);
        pager.add(nextButton);

        footer.add(totalLabel, BorderLayout.WEST);
        footer.add(pager, BorderLayout.EAST);
        return footer;
    }

    /**
     * 异步加载指定页，结果回到 EDT 渲染
     */
    private void loadPage(int targetPage) {
        int requestPage = Math.max(targetPage, 1);
        previousButton.setEnabled(false);
        nextButton.setEnabled(false);
        pageLabel.setText("加载中...");

        ExecutorServiceUtil.getGlobalExecutorService().execute(() -> {
            try {
                ScheduledTaskLogPage result = service.listExecutionLogs(task.getId(), requestPage, PAGE_SIZE);
                SwingUtilities.invokeLater(() -> renderPage(result));
            } catch (Exception e) {
                log.error("加载定时任务执行日志失败：{}", task.getBeanName(), e);
                SwingUtilities.invokeLater(() -> renderMessage("加载失败：" + rootMessage(e)));
            }
        });
    }

    private void renderPage(ScheduledTaskLogPage result) {
        int loadedTotalPages = (int) Math.max(1, (result.getTotal() + PAGE_SIZE - 1) / PAGE_SIZE);
        if (result.getPage() > loadedTotalPages) {
            loadPage(loadedTotalPages);
            return;
        }

        page = result.getPage();
        totalPages = loadedTotalPages;
        totalLabel.setText("共 " + result.getTotal() + " 条记录");
        pageLabel.setText("第 " + page + "/" + totalPages + " 页");
        boolean hasContent = result.getTotal() > 0;
        previousButton.setEnabled(page > 1);
        nextButton.setEnabled(page < totalPages);

        listPanel.removeAll();
        List<ScheduledTaskLog> items = result.getItems();
        if (items.isEmpty()) {
            listPanel.add(createPlaceholder(hasContent ? "该页暂无记录" : "暂无执行记录"));
        } else {
            for (ScheduledTaskLog item : items) {
                listPanel.add(createLogRow(item));
            }
        }
        listPanel.revalidate();
        listPanel.repaint();
        scrollPane.getVerticalScrollBar().setValue(0);
    }

    private void renderMessage(String message) {
        listPanel.removeAll();
        listPanel.add(createPlaceholder(message));
        listPanel.revalidate();
        listPanel.repaint();
        pageLabel.setText("第 " + page + "/" + totalPages + " 页");
        previousButton.setEnabled(page > 1);
        nextButton.setEnabled(false);
    }

    private JPanel createLogRow(ScheduledTaskLog item) {
        JPanel row = new JPanel(new BorderLayout(12, 0));
        row.setBackground(Colors.CARD_BACKGROUND);
        row.setAlignmentX(Component.LEFT_ALIGNMENT);
        row.setMaximumSize(new Dimension(Integer.MAX_VALUE, 70));
        row.setBorder(new CompoundBorder(new MatteBorder(0, 0, 1, 0, DIVIDER),
                new EmptyBorder(10, 2, 10, 2)));

        JPanel statusBox = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
        statusBox.setOpaque(false);
        statusBox.setPreferredSize(new Dimension(68, 28));
        statusBox.add(createStatusChip(item.getExecuteStatus()));

        JPanel center = new JPanel();
        center.setLayout(new BoxLayout(center, BoxLayout.Y_AXIS));
        center.setOpaque(false);

        JLabel timeLabel = new JLabel(formatTime(item.getStartTime()) + "  ·  " + triggerText(item));
        timeLabel.setFont(FontUtil.getDefaultFont(15));
        timeLabel.setForeground(Colors.DARKER);
        timeLabel.setAlignmentX(Component.LEFT_ALIGNMENT);

        String summary = item.getResultMsg() == null || item.getResultMsg().isBlank()
                ? "暂无结果说明" : item.getResultMsg();
        JLabel messageLabel = new JLabel(toSingleLine(summary));
        messageLabel.setFont(FontUtil.getDefaultFont(15));
        messageLabel.setForeground(TEXT_SECONDARY);
        messageLabel.setAlignmentX(Component.LEFT_ALIGNMENT);
        messageLabel.setToolTipText(summary);

        center.add(timeLabel);
        center.add(Box.createVerticalStrut(3));
        center.add(messageLabel);

        JLabel durationLabel = new JLabel(item.getDuration() == null ? "--" : item.getDuration() + " ms");
        durationLabel.setFont(FontUtil.getDefaultFont(15));
        durationLabel.setForeground(TEXT_SECONDARY);
        durationLabel.setVerticalAlignment(SwingConstants.CENTER);
        durationLabel.setBorder(new EmptyBorder(0, 8, 0, 2));

        row.add(statusBox, BorderLayout.WEST);
        row.add(center, BorderLayout.CENTER);
        row.add(durationLabel, BorderLayout.EAST);

        row.setToolTipText("双击查看执行详情");
        MouseAdapter detailListener = new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                if (e.getClickCount() == 2) {
                    showDetail(item);
                }
            }
        };
        bindMouseListener(row, detailListener);
        return row;
    }

    private JLabel createStatusChip(String status) {
        String text;
        Color foreground;
        Color background;
        if ("SUCCESS".equals(status)) {
            text = "成功";
            foreground = Colors.MAIN_COLOR_DARKER;
            background = CHIP_GREEN_BACKGROUND;
        } else if ("FAIL".equals(status)) {
            text = "失败";
            foreground = Colors.RED;
            background = CHIP_RED_BACKGROUND;
        } else if ("RUNNING".equals(status)) {
            text = "运行中";
            foreground = RUNNING_COLOR;
            background = CHIP_ORANGE_BACKGROUND;
        } else {
            text = status == null ? "未知" : status;
            foreground = TEXT_SECONDARY;
            background = new Color(243, 243, 243);
        }
        return new StatusChip(text, foreground, background);
    }

    private String triggerText(ScheduledTaskLog item) {
        if (item.getTriggerName() == null || item.getTriggerName().isBlank()) {
            return "手动触发";
        }
        return "自动触发";
    }

    private void showDetail(ScheduledTaskLog item) {
        StringBuilder text = new StringBuilder();
        text.append("任务：").append(task.getTaskName()).append('\n');
        text.append("状态：").append(statusText(item.getExecuteStatus())).append('\n');
        text.append("触发方式：").append(triggerText(item)).append('\n');
        text.append("开始时间：").append(formatTime(item.getStartTime())).append('\n');
        text.append("结束时间：").append(formatTime(item.getEndTime())).append('\n');
        text.append("耗时：").append(item.getDuration() == null ? "--" : item.getDuration() + " ms").append('\n');
        if (item.getResultMsg() != null && !item.getResultMsg().isBlank()) {
            text.append("\n结果说明：\n").append(item.getResultMsg()).append('\n');
        }
        if (item.getExceptionMsg() != null && !item.getExceptionMsg().isBlank()) {
            text.append("\n异常信息：\n").append(item.getExceptionMsg());
        }

        JTextArea area = new JTextArea(text.toString(), 16, 68);
        area.setEditable(false);
        area.setLineWrap(true);
        area.setWrapStyleWord(true);
        area.setFont(FontUtil.getDefaultFont(15));
        area.setBackground(Colors.CARD_BACKGROUND);
        area.setCaretPosition(0);

        JScrollPane pane = new JScrollPane(area);
        pane.setPreferredSize(new Dimension(700, 340));
        pane.setBorder(new LineBorder(DIVIDER));
        JOptionPane.showMessageDialog(this, pane, "执行详情", JOptionPane.PLAIN_MESSAGE);
    }

    private String statusText(String status) {
        return switch (status == null ? "" : status) {
            case "SUCCESS" -> "成功";
            case "FAIL" -> "失败";
            case "RUNNING" -> "运行中";
            default -> status;
        };
    }

    private String formatTime(Long time) {
        return time == null ? "--" : timeFormat.format(new Date(time));
    }

    private String toSingleLine(String value) {
        return value.replace('\n', ' ').replace('\r', ' ');
    }

    /**
     * 为整行及其子组件绑定鼠标事件，点击文字也能触发详情
     */
    private void bindMouseListener(Component component, MouseAdapter listener) {
        component.addMouseListener(listener);
        if (component instanceof Container container) {
            for (Component child : container.getComponents()) {
                bindMouseListener(child, listener);
            }
        }
    }

    private JPanel createPlaceholder(String message) {
        JPanel panel = new JPanel(new GridBagLayout());
        panel.setOpaque(false);
        panel.setAlignmentX(Component.LEFT_ALIGNMENT);
        panel.setMaximumSize(new Dimension(Integer.MAX_VALUE, 260));
        panel.setPreferredSize(new Dimension(0, 240));

        JLabel label = new JLabel(message);
        label.setFont(FontUtil.getDefaultFont(14));
        label.setForeground(TEXT_TERTIARY);
        panel.add(label);
        return panel;
    }

    private String rootMessage(Exception e) {
        Throwable cause = e;
        while (cause.getCause() != null && cause.getCause() != cause) {
            cause = cause.getCause();
        }
        String message = cause.getMessage();
        return message == null || message.isBlank() ? "请查看运行日志" : message;
    }

    /**
     * 纵向列表容器，宽度始终跟随滚动视口
     */
    private static class ListPanel extends JPanel implements Scrollable {

        ListPanel() {
            setLayout(new BoxLayout(this, BoxLayout.Y_AXIS));
            setBackground(Colors.CARD_BACKGROUND);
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
     * 圆角状态标签
     */
    private static class StatusChip extends JLabel {
        private final Color backgroundColor;

        StatusChip(String text, Color foreground, Color backgroundColor) {
            super(text);
            this.backgroundColor = backgroundColor;
            setOpaque(false);
            setFont(FontUtil.getDefaultFont(15));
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
}