package cn.shu.wechat.swing.frames;

import cn.shu.wechat.swing.components.Colors;
import cn.shu.wechat.utils.FontUtil;
import cn.shu.wechat.utils.IconUtil;

import javax.swing.*;
import javax.swing.border.MatteBorder;
import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;

/**
 * 自定义窗口标题栏。
 * 窗口去掉系统边框后，由该组件承担标题展示、窗口拖拽以及最小化/最大化/关闭操作，
 * 应用自身的标题（微信）也只在这一次绘制，避免与系统标题栏重复。
 *
 * @author 舒新胜
 */
public class WindowTitleBar extends JPanel {

    /**
     * 标题栏高度
     */
    public static final int HEIGHT = 46;

    private static final int ICON_SIZE = 20;

    /**
     * 窗口按钮图标尺寸
     */
    private static final int CONTROL_ICON_SIZE = 14;

    private static final int CONTROL_WIDTH = 40;

    private static final int CONTROL_HEIGHT = 28;

    private final MainFrame frame;

    private final JLabel titleLabel;

    private final JLabel maxLabel;

    private final ImageIcon maxIcon;

    private final ImageIcon restoreIcon;

    /**
     * 是否处于最大化状态
     */
    private boolean maximized;

    /**
     * 最大化前的窗口位置与大小
     */
    private Rectangle normalBounds;

    /**
     * 拖拽起点（相对标题栏）
     */
    private Point dragPoint;

    public WindowTitleBar(MainFrame frame) {
        this.frame = frame;
        this.maxIcon = IconUtil.getIcon(this, "/image/window_max.png", CONTROL_ICON_SIZE, CONTROL_ICON_SIZE);
        this.restoreIcon = IconUtil.getIcon(this, "/image/window_restore.png", CONTROL_ICON_SIZE, CONTROL_ICON_SIZE);
        this.titleLabel = createTitleLabel();
        this.maxLabel = createControlLabel(maxIcon, "最大化");

        initView();
        initListeners();
    }

    private JLabel createTitleLabel() {
        JLabel label = new JLabel("微信");
        label.setIcon(IconUtil.getIcon(this, "/image/ic_launcher.png", ICON_SIZE, ICON_SIZE));
        label.setIconTextGap(8);
        label.setFont(FontUtil.getDefaultFont(16));
        label.setForeground(Colors.TEXT_SECONDARY);
        return label;
    }

    private JLabel createControlLabel(ImageIcon icon, String tooltip) {
        JLabel label = new JLabel(icon);
        label.setHorizontalAlignment(JLabel.CENTER);
        label.setVerticalAlignment(JLabel.CENTER);
        label.setOpaque(false);
        label.setToolTipText(tooltip);
        label.setCursor(new Cursor(Cursor.HAND_CURSOR));
        label.setPreferredSize(new Dimension(CONTROL_WIDTH, CONTROL_HEIGHT));
        label.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseEntered(MouseEvent e) {
                label.setOpaque(true);
                label.setBackground(Colors.SIDE_BAR_ITEM_ACTIVE);
                label.repaint();
            }

            @Override
            public void mouseExited(MouseEvent e) {
                label.setOpaque(false);
                label.repaint();
            }
        });
        return label;
    }

    private void initView() {
        setLayout(new BorderLayout());
        setBackground(Colors.WINDOW_BACKGROUND_LIGHT);
        setBorder(new MatteBorder(0, 0, 1, 0, Colors.LIGHT_GRAY));
        setPreferredSize(new Dimension(0, HEIGHT));

        JPanel titlePanel = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
        titlePanel.setOpaque(false);
        titlePanel.setBorder(new javax.swing.border.EmptyBorder(0, 16, 0, 0));
        titlePanel.add(titleLabel);

        JPanel controlPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT, 0, 0));
        controlPanel.setOpaque(false);

        JLabel minLabel = createControlLabel(IconUtil.getIcon(this, "/image/window_min.png", CONTROL_ICON_SIZE, CONTROL_ICON_SIZE), "最小化");
        JLabel closeLabel = createControlLabel(IconUtil.getIcon(this, "/image/close.png", CONTROL_ICON_SIZE, CONTROL_ICON_SIZE), "关闭");
        closeLabel.setToolTipText("关闭");
        minLabel.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                frame.setExtendedState(JFrame.ICONIFIED);
            }
        });
        maxLabel.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                toggleMaximize();
            }
        });
        closeLabel.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                // 与系统标题栏关闭行为保持一致：隐藏窗口并保留托盘
                frame.setVisible(false);
            }
        });

        controlPanel.add(minLabel);
        controlPanel.add(maxLabel);
        controlPanel.add(closeLabel);
        // 关闭按钮右侧留出与窗口边缘的距离
        controlPanel.setBorder(new javax.swing.border.EmptyBorder(0, 0, 0, 8));

        add(titlePanel, BorderLayout.CENTER);
        add(controlPanel, BorderLayout.EAST);
    }

    private void initListeners() {
        MouseAdapter dragAdapter = new MouseAdapter() {
            @Override
            public void mousePressed(MouseEvent e) {
                dragPoint = e.getPoint();
            }

            @Override
            public void mouseDragged(MouseEvent e) {
                if (dragPoint == null || maximized) {
                    return;
                }
                Point location = frame.getLocation();
                frame.setLocation(location.x + e.getX() - dragPoint.x, location.y + e.getY() - dragPoint.y);
            }

            @Override
            public void mouseClicked(MouseEvent e) {
                if (e.getClickCount() == 2 && SwingUtilities.isLeftMouseButton(e)) {
                    toggleMaximize();
                }
            }
        };
        installDragListener(this, dragAdapter);
    }

    /**
     * 标题栏及其子组件都需要支持拖拽，否则事件被子组件吞掉后窗口无法移动
     */
    private void installDragListener(Component component, MouseAdapter adapter) {
        if (component instanceof JLabel label && label.getToolTipText() != null
                && ("最小化".equals(label.getToolTipText())
                || "最大化".equals(label.getToolTipText())
                || "关闭".equals(label.getToolTipText()))) {
            return;
        }
        component.addMouseListener(adapter);
        component.addMouseMotionListener(adapter);
        if (component instanceof Container container) {
            for (Component child : container.getComponents()) {
                installDragListener(child, adapter);
            }
        }
    }

    /**
     * 最大化/还原窗口
     */
    public void toggleMaximize() {
        if (maximized) {
            frame.setBounds(normalBounds);
            maxLabel.setIcon(maxIcon);
            maxLabel.setToolTipText("最大化");
            maximized = false;
        } else {
            normalBounds = frame.getBounds();
            frame.setBounds(GraphicsEnvironment.getLocalGraphicsEnvironment().getMaximumWindowBounds());
            maxLabel.setIcon(restoreIcon);
            maxLabel.setToolTipText("向下还原");
            maximized = true;
        }
    }

    public boolean isMaximized() {
        return maximized;
    }
}