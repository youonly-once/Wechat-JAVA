package cn.shu.wechat.swing.frames;

import cn.shu.wechat.swing.components.Colors;
import cn.shu.wechat.swing.components.GBC;
import cn.shu.wechat.swing.components.RCButton;
import cn.shu.wechat.swing.components.RCSwitch;
import cn.shu.wechat.task.schedule.JobOption;
import cn.shu.wechat.task.schedule.ScheduledTaskService;
import cn.shu.wechat.task.schedule.ScheduledTaskView;
import cn.shu.wechat.utils.ExecutorServiceUtil;
import cn.shu.wechat.utils.FontUtil;
import cn.shu.wechat.utils.SpringContextHolder;
import lombok.extern.log4j.Log4j2;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.border.LineBorder;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import java.awt.*;
import java.awt.event.FocusAdapter;
import java.awt.event.FocusEvent;
import java.awt.event.KeyEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.ArrayList;
import java.util.List;

/**
 * 定时任务新建 / 编辑对话框。
 * 支持任务选择、任务参数填写、Cron 快捷模板、下次执行时间预览与启停设置。
 *
 * @author 舒新胜
 */
@Log4j2
public class ScheduledTaskEditDialog extends JDialog {

    private static final int DIALOG_WIDTH = 560;

    private static final Color TEXT_SECONDARY = new Color(153, 153, 153);
    private static final Color TEXT_TERTIARY = new Color(178, 178, 178);
    private static final Color DIVIDER = new Color(238, 238, 238);

    private final boolean createMode;

    private final List<JobOption> options;

    private final ScheduledTaskView editingTask;

    private final Runnable onSaved;

    private JComboBox<JobOption> jobComboBox;
    private RoundedTextField cronField;
    private RoundedTextField descriptionField;
    private RCSwitch enabledSwitch;
    private JLabel previewLabel;
    private JLabel errorLabel;
    private RCButton saveButton;
    private RCButton cancelButton;

    /**
     * 当前任务声明的参数名称，随所选任务变化
     */
    private final List<String> paramLabels = new ArrayList<>();

    /**
     * 参数输入框，顺序与 {@link #paramLabels} 一致
     */
    private final List<RoundedTextField> paramFields = new ArrayList<>();

    private JPanel paramsPanel;

    /**
     * 需要预留的参数行数：新建时取所有待选任务中参数最多的一个，避免切换任务后高度不够
     */
    private int reservedParamRows;

    /**
     * 新建任务
     */
    public ScheduledTaskEditDialog(Frame owner, List<JobOption> options, Runnable onSaved) {
        super(owner, true);
        this.createMode = true;
        this.options = options;
        this.editingTask = null;
        this.onSaved = onSaved;
        if (!options.isEmpty()) {
            paramLabels.addAll(options.get(0).getParamLabels());
        }
        reservedParamRows = options.stream().mapToInt(option -> option.getParamLabels().size()).max().orElse(0);

        initComponents();
        initView();
        initData();
        setListeners();
    }

    /**
     * 编辑任务
     */
    public ScheduledTaskEditDialog(Frame owner, ScheduledTaskView task, Runnable onSaved) {
        super(owner, true);
        this.createMode = false;
        this.options = List.of();
        this.editingTask = task;
        this.onSaved = onSaved;
        paramLabels.addAll(service().getJobParamLabels(task.getBeanName()));
        reservedParamRows = paramLabels.size();

        initComponents();
        initView();
        initData();
        setListeners();
    }

    private void initComponents() {
        int height = (createMode ? 530 : 500) + reservedParamRows * 62;
        setTitle(createMode ? "新建定时任务" : "编辑定时任务");
        setUndecorated(true);
        setResizable(false);
        setSize(DIALOG_WIDTH, height);

        MainFrame mainFrame = MainFrame.getContext();
        if (mainFrame != null) {
            Rectangle screen = GraphicsEnvironment.getLocalGraphicsEnvironment().getMaximumWindowBounds();
            int posX = mainFrame.getX() + (mainFrame.currentWindowWidth - DIALOG_WIDTH) / 2;
            int posY = mainFrame.getY() + (mainFrame.currentWindowHeight - height) / 2;
            // 参数较多时对话框会变高，限制在屏幕可用区域内
            posX = Math.max(screen.x, Math.min(posX, screen.x + screen.width - DIALOG_WIDTH));
            posY = Math.max(screen.y, Math.min(posY, screen.y + screen.height - height));
            setLocation(posX, posY);
        } else {
            setLocationRelativeTo(null);
        }
        getRootPane().setBorder(new LineBorder(Colors.DIALOG_BORDER));
        getContentPane().setBackground(Color.WHITE);

        jobComboBox = new JComboBox<>();
        jobComboBox.setFont(FontUtil.getDefaultFont(14));
        jobComboBox.setBackground(Color.WHITE);
        jobComboBox.setBorder(new EmptyBorder(2, 4, 2, 4));
        jobComboBox.setRenderer(new DefaultListCellRenderer() {
            @Override
            public Component getListCellRendererComponent(JList<?> list, Object value, int index,
                                                          boolean isSelected, boolean cellHasFocus) {
                JLabel label = (JLabel) super.getListCellRendererComponent(list, value, index, isSelected, cellHasFocus);
                label.setText(value instanceof JobOption option ? option.getTaskName() : "");
                label.setFont(FontUtil.getDefaultFont(14));
                label.setBorder(new EmptyBorder(4, 6, 4, 6));
                return label;
            }
        });

        cronField = new RoundedTextField();
        cronField.setFont(FontUtil.getDefaultFont(14));
        cronField.setToolTipText("格式：秒 分 时 日 月 周，例如 0 */10 * * * ?");

        descriptionField = new RoundedTextField();
        descriptionField.setFont(FontUtil.getDefaultFont(14));

        enabledSwitch = new RCSwitch();
        enabledSwitch.setSelected(true);

        previewLabel = new JLabel();
        previewLabel.setFont(FontUtil.getDefaultFont(13));

        errorLabel = new JLabel(" ");
        errorLabel.setFont(FontUtil.getDefaultFont(13));
        errorLabel.setForeground(Colors.RED);

        saveButton = new RCButton(createMode ? "创建任务" : "保存修改", Colors.MAIN_COLOR,
                Colors.MAIN_COLOR_DARKER, Colors.MAIN_COLOR_DARKER);
        saveButton.setFont(FontUtil.getDefaultFont(14));
        saveButton.setPreferredSize(new Dimension(104, 36));

        cancelButton = new RCButton("取消", new Color(246, 246, 246),
                new Color(236, 236, 236), new Color(226, 226, 226));
        cancelButton.setFont(FontUtil.getDefaultFont(14));
        cancelButton.setForeground(new Color(90, 90, 90));
        cancelButton.setPreferredSize(new Dimension(84, 36));
    }

    private void initView() {
        setLayout(new BorderLayout());
        add(createHeader(), BorderLayout.NORTH);
        add(createContent(), BorderLayout.CENTER);
        add(createFooter(), BorderLayout.SOUTH);
    }

    private JPanel createHeader() {
        JPanel header = new JPanel(new BorderLayout());
        header.setBackground(Color.WHITE);
        header.setBorder(new javax.swing.border.CompoundBorder(
                new javax.swing.border.MatteBorder(0, 0, 1, 0, DIVIDER),
                new EmptyBorder(16, 22, 14, 18)));

        JLabel title = new JLabel(createMode ? "新建定时任务" : "编辑定时任务");
        title.setFont(FontUtil.getDefaultFont(18, Font.BOLD));
        title.setForeground(Colors.DARKER);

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

        header.add(title, BorderLayout.WEST);
        header.add(closeLabel, BorderLayout.EAST);
        return header;
    }

    private JPanel createContent() {
        JPanel content = new JPanel(new GridBagLayout());
        content.setBackground(Color.WHITE);
        content.setBorder(new EmptyBorder(20, 22, 6, 22));

        int row = 0;

        if (createMode) {
            content.add(createFieldRow("选择任务", jobComboBox),
                    new GBC(0, row++).setFill(GBC.HORIZONTAL).setWeight(1, 0).setInsets(0, 0, 16, 0));
        } else {
            content.add(createTaskSummary(), new GBC(0, row++).setFill(GBC.HORIZONTAL).setWeight(1, 0).setInsets(0, 0, 16, 0));
        }

        paramsPanel = new JPanel();
        paramsPanel.setLayout(new BoxLayout(paramsPanel, BoxLayout.Y_AXIS));
        paramsPanel.setOpaque(false);
        content.add(paramsPanel, new GBC(0, row++).setFill(GBC.HORIZONTAL).setWeight(1, 0).setInsets(0, 0, 16, 0));

        content.add(createCronRow(), new GBC(0, row++).setFill(GBC.HORIZONTAL).setWeight(1, 0).setInsets(0, 0, 8, 0));
        content.add(createCronPresetRow(), new GBC(0, row++).setFill(GBC.HORIZONTAL).setWeight(1, 0).setInsets(0, 0, 10, 0));
        content.add(previewLabel, new GBC(0, row++).setFill(GBC.HORIZONTAL).setWeight(1, 0).setInsets(0, 1, 16, 0));
        content.add(createFieldRow("任务描述", descriptionField),
                new GBC(0, row++).setFill(GBC.HORIZONTAL).setWeight(1, 0).setInsets(0, 0, 16, 0));
        content.add(createEnabledRow(), new GBC(0, row++).setFill(GBC.HORIZONTAL).setWeight(1, 0));
        content.add(Box.createVerticalGlue(), new GBC(0, row).setFill(GBC.BOTH).setWeight(1, 1));
        return content;
    }

    /**
     * 按任务声明的参数重建参数输入框
     *
     * @param labels 参数名称
     * @param values 已有参数值，新建时传 null
     */
    private void rebuildParams(List<String> labels, List<String> values) {
        paramLabels.clear();
        paramLabels.addAll(labels);
        paramFields.clear();
        paramsPanel.removeAll();
        for (int i = 0; i < labels.size(); i++) {
            RoundedTextField field = new RoundedTextField();
            field.setFont(FontUtil.getDefaultFont(14));
            if (values != null && i < values.size() && values.get(i) != null) {
                field.setText(values.get(i));
            }
            paramFields.add(field);
            if (i > 0) {
                paramsPanel.add(Box.createVerticalStrut(12));
            }
            JPanel fieldRow = createFieldRow(labels.get(i), field);
            fieldRow.setMaximumSize(new Dimension(Integer.MAX_VALUE, fieldRow.getPreferredSize().height));
            paramsPanel.add(fieldRow);
        }
        paramsPanel.setVisible(!labels.isEmpty());
        paramsPanel.revalidate();
        paramsPanel.repaint();
    }

    /**
     * 读取并校验参数输入框，参数缺失时返回 null
     */
    private List<String> collectParams() {
        List<String> params = new ArrayList<>(paramLabels.size());
        for (int i = 0; i < paramLabels.size(); i++) {
            String value = i < paramFields.size() ? paramFields.get(i).getText().trim() : "";
            if (value.isEmpty()) {
                showFormError("请填写「" + paramLabels.get(i) + "」");
                return null;
            }
            params.add(value);
        }
        return params;
    }

    private JPanel createFieldRow(String labelText, JComponent field) {
        JPanel row = new JPanel();
        row.setLayout(new BoxLayout(row, BoxLayout.Y_AXIS));
        row.setOpaque(false);

        JLabel label = new JLabel(labelText);
        label.setFont(FontUtil.getDefaultFont(13));
        label.setForeground(TEXT_SECONDARY);
        label.setAlignmentX(Component.LEFT_ALIGNMENT);

        field.setAlignmentX(Component.LEFT_ALIGNMENT);
        field.setMaximumSize(new Dimension(Integer.MAX_VALUE, 36));
        field.setPreferredSize(new Dimension(400, 36));

        row.add(label);
        row.add(Box.createVerticalStrut(6));
        row.add(field);
        return row;
    }

    private JPanel createTaskSummary() {
        JPanel panel = new JPanel();
        panel.setLayout(new BoxLayout(panel, BoxLayout.Y_AXIS));
        panel.setBackground(new Color(248, 248, 248));
        panel.setBorder(new EmptyBorder(12, 14, 12, 14));

        JLabel name = new JLabel(editingTask.getTaskName());
        name.setFont(FontUtil.getDefaultFont(15, Font.BOLD));
        name.setForeground(Colors.DARKER);
        name.setAlignmentX(Component.LEFT_ALIGNMENT);

        JLabel beanName = new JLabel(editingTask.getBeanName());
        beanName.setFont(FontUtil.getDefaultFont(13));
        beanName.setForeground(TEXT_TERTIARY);
        beanName.setAlignmentX(Component.LEFT_ALIGNMENT);

        panel.add(name);
        panel.add(Box.createVerticalStrut(4));
        panel.add(beanName);
        panel.setMaximumSize(new Dimension(Integer.MAX_VALUE, 62));
        return panel;
    }

    private JPanel createCronRow() {
        JPanel row = new JPanel();
        row.setLayout(new BoxLayout(row, BoxLayout.Y_AXIS));
        row.setOpaque(false);

        JLabel label = new JLabel("Cron 表达式");
        label.setFont(FontUtil.getDefaultFont(13));
        label.setForeground(TEXT_SECONDARY);
        label.setAlignmentX(Component.LEFT_ALIGNMENT);

        JLabel hint = new JLabel("秒 分 时 日 月 周");
        hint.setFont(FontUtil.getDefaultFont(13));
        hint.setForeground(TEXT_TERTIARY);

        JPanel labelRow = new JPanel(new BorderLayout());
        labelRow.setOpaque(false);
        labelRow.setAlignmentX(Component.LEFT_ALIGNMENT);
        labelRow.add(label, BorderLayout.WEST);
        labelRow.add(hint, BorderLayout.EAST);

        cronField.setAlignmentX(Component.LEFT_ALIGNMENT);
        cronField.setMaximumSize(new Dimension(Integer.MAX_VALUE, 36));
        cronField.setPreferredSize(new Dimension(400, 36));

        row.add(labelRow);
        row.add(Box.createVerticalStrut(6));
        row.add(cronField);
        return row;
    }

    private JPanel createCronPresetRow() {
        JPanel row = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        row.setOpaque(false);

        row.add(new PresetButton("每 5 分钟", "0 */5 * * * ?"));
        row.add(new PresetButton("每小时", "0 0 * * * ?"));
        row.add(new PresetButton("每天 09:00", "0 0 9 * * ?"));
        row.add(new PresetButton("每周一 09:00", "0 0 9 ? * MON"));
        return row;
    }

    private JPanel createEnabledRow() {
        JPanel row = new JPanel(new BorderLayout());
        row.setOpaque(false);
        row.setBorder(new EmptyBorder(2, 0, 0, 0));

        JPanel textPanel = new JPanel();
        textPanel.setLayout(new BoxLayout(textPanel, BoxLayout.Y_AXIS));
        textPanel.setOpaque(false);

        JLabel title = new JLabel("启用任务");
        title.setFont(FontUtil.getDefaultFont(14));
        title.setForeground(Colors.DARKER);
        title.setAlignmentX(Component.LEFT_ALIGNMENT);

        JLabel hint = new JLabel("启用后按 Cron 表达式自动执行");
        hint.setFont(FontUtil.getDefaultFont(13));
        hint.setForeground(TEXT_TERTIARY);
        hint.setAlignmentX(Component.LEFT_ALIGNMENT);

        textPanel.add(title);
        textPanel.add(Box.createVerticalStrut(3));
        textPanel.add(hint);

        JPanel switchPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT, 0, 8));
        switchPanel.setOpaque(false);
        switchPanel.add(enabledSwitch);

        row.add(textPanel, BorderLayout.WEST);
        row.add(switchPanel, BorderLayout.EAST);
        return row;
    }

    private JPanel createFooter() {
        JPanel footer = new JPanel(new BorderLayout());
        footer.setBackground(Color.WHITE);
        footer.setBorder(new javax.swing.border.CompoundBorder(
                new javax.swing.border.MatteBorder(1, 0, 0, 0, DIVIDER),
                new EmptyBorder(12, 22, 14, 22)));

        errorLabel.setBorder(new EmptyBorder(0, 2, 0, 0));

        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        buttons.setOpaque(false);
        buttons.add(cancelButton);
        buttons.add(saveButton);

        footer.add(errorLabel, BorderLayout.CENTER);
        footer.add(buttons, BorderLayout.EAST);
        return footer;
    }

    private void initData() {
        if (createMode && !options.isEmpty()) {
            options.forEach(jobComboBox::addItem);
            jobComboBox.setSelectedIndex(0);
            applyOption((JobOption) jobComboBox.getSelectedItem());
        } else if (!createMode) {
            cronField.setText(editingTask.getCron());
            descriptionField.setText(editingTask.getDescription() == null ? "" : editingTask.getDescription());
            enabledSwitch.setSelected(editingTask.isEnabled());
            rebuildParams(paramLabels, editingTask.getParams());
        }
        updatePreview();
    }

    private void applyOption(JobOption option) {
        if (option == null) {
            return;
        }
        cronField.setText(option.getDefaultCron());
        descriptionField.setText(option.getDescription() == null ? "" : option.getDescription());
        rebuildParams(option.getParamLabels(), null);
        updatePreview();
    }

    private void setListeners() {
        jobComboBox.addActionListener(e -> applyOption((JobOption) jobComboBox.getSelectedItem()));
        cronField.getDocument().addDocumentListener(new DocumentListener() {
            @Override
            public void insertUpdate(DocumentEvent e) {
                updatePreview();
            }

            @Override
            public void removeUpdate(DocumentEvent e) {
                updatePreview();
            }

            @Override
            public void changedUpdate(DocumentEvent e) {
                updatePreview();
            }
        });

        saveButton.addActionListener(e -> save());
        cancelButton.addActionListener(e -> dispose());

        getRootPane().registerKeyboardAction(e -> dispose(),
                KeyStroke.getKeyStroke(KeyEvent.VK_ESCAPE, 0), JComponent.WHEN_IN_FOCUSED_WINDOW);
        getRootPane().setDefaultButton(saveButton);
    }

    private void updatePreview() {
        String cron = cronField.getText() == null ? "" : cronField.getText().trim();
        errorLabel.setText(" ");
        if (cron.isEmpty()) {
            previewLabel.setText("请输入 Cron 表达式");
            previewLabel.setForeground(TEXT_TERTIARY);
            return;
        }
        String nextFireTime = service().previewNextFireTime(cron);
        if (nextFireTime == null) {
            previewLabel.setText("Cron 表达式不合法，无法计算下次执行时间");
            previewLabel.setForeground(Colors.RED);
        } else {
            previewLabel.setText("下次执行：" + nextFireTime);
            previewLabel.setForeground(Colors.MAIN_COLOR_DARKER);
        }
    }

    private void save() {
        String cron = cronField.getText() == null ? "" : cronField.getText().trim();
        String description = descriptionField.getText() == null ? "" : descriptionField.getText().trim();
        boolean enabled = enabledSwitch.isSelected();

        if (cron.isEmpty()) {
            showFormError("请填写 Cron 表达式");
            return;
        }
        if (service().previewNextFireTime(cron) == null) {
            showFormError("Cron 表达式不合法，格式为：秒 分 时 日 月 周");
            return;
        }
        if (createMode && jobComboBox.getSelectedItem() == null) {
            showFormError("请选择要添加的任务");
            return;
        }
        List<String> params = collectParams();
        if (params == null) {
            return;
        }

        saveButton.setEnabled(false);
        cancelButton.setEnabled(false);
        String originText = saveButton.getText();
        saveButton.setText("保存中...");

        ExecutorServiceUtil.getGlobalExecutorService().execute(() -> {
            try {
                if (createMode) {
                    JobOption option = (JobOption) jobComboBox.getSelectedItem();
                    service().createTask(option.getBeanName(), cron, description, enabled, params);
                } else {
                    service().updateTask(editingTask.getId(), cron, description, enabled, params);
                }
                SwingUtilities.invokeLater(() -> {
                    dispose();
                    if (onSaved != null) {
                        onSaved.run();
                    }
                });
            } catch (Exception e) {
                log.error("保存定时任务失败", e);
                SwingUtilities.invokeLater(() -> {
                    saveButton.setText(originText);
                    saveButton.setEnabled(true);
                    cancelButton.setEnabled(true);
                    showFormError(rootMessage(e));
                });
            }
        });
    }

    private void showFormError(String message) {
        errorLabel.setText(message);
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
     * 圆角输入框
     */
    private static class RoundedTextField extends JTextField {
        private boolean focused;

        RoundedTextField() {
            setOpaque(false);
            setBorder(new EmptyBorder(0, 12, 0, 12));
            setForeground(Colors.DARKER);
            setCaretColor(Color.GRAY);
            addFocusListener(new FocusAdapter() {
                @Override
                public void focusGained(FocusEvent e) {
                    focused = true;
                    repaint();
                }

                @Override
                public void focusLost(FocusEvent e) {
                    focused = false;
                    repaint();
                }
            });
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(new Color(248, 248, 248));
            g2.fillRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 8, 8);
            g2.setColor(focused ? Colors.MAIN_COLOR : new Color(228, 228, 228));
            g2.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 8, 8);
            g2.dispose();
            super.paintComponent(g);
        }
    }

    /**
     * Cron 快捷模板按钮
     */
    private class PresetButton extends JButton {
        private final String cron;
        private boolean hover;

        PresetButton(String text, String cron) {
            super(text);
            this.cron = cron;
            setFont(FontUtil.getDefaultFont(13));
            setForeground(new Color(100, 100, 100));
            setContentAreaFilled(false);
            setBorderPainted(false);
            setFocusPainted(false);
            setOpaque(false);
            setBorder(new EmptyBorder(4, 10, 4, 10));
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
            addActionListener(e -> {
                cronField.setText(this.cron);
                cronField.requestFocusInWindow();
            });
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(hover ? new Color(238, 238, 238) : new Color(246, 246, 246));
            g2.fillRoundRect(0, 0, getWidth(), getHeight(), getHeight(), getHeight());
            g2.dispose();
            super.paintComponent(g);
        }
    }
}
