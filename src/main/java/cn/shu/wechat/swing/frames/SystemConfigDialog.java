package cn.shu.wechat.swing.frames;

import cn.shu.wechat.swing.components.*;
import cn.shu.wechat.swing.panels.MePanel;
import cn.shu.wechat.swing.panels.setting.*;
import cn.shu.wechat.utils.FontUtil;

import javax.swing.*;
import javax.swing.border.CompoundBorder;
import javax.swing.border.EmptyBorder;
import javax.swing.border.LineBorder;
import javax.swing.border.MatteBorder;
import java.awt.*;
import java.awt.event.*;
import java.util.ArrayList;

/**
 * 系统设置窗口。
 * 结构参照微信「设置」：顶部标题栏 + 左侧导航 + 右侧内容 + 底部操作栏。
 *
 * Created by 舒新胜 on 07/06/2017.
 */
public class SystemConfigDialog extends JDialog {

    private JPanel buttonPanel;
    //private JButton cancelButton;
    private JButton okButton;

    private JPanel settingPanel;
    private JPanel settingMenuPanel;
    private JPanel settingAreaPanel;
    private SettingNavItem changeAvatarLabel;
    private SettingNavItem changePasswordLabel;
    private SettingNavItem meLabel;
    private SettingNavItem aboutLabel;
    private SettingNavItem clearCacheLabel;
    private SettingNavItem robotLabel;
    private SettingNavItem privacyLabel;
    public static final String APPEARANCE = "APPEARANCE";

    private ChangeAvatarPanel changeAvatarPanel;
    private ChangePasswordPanel changePasswordPanel;
    private MePanel mePanel;
    private AboutPanel aboutPanel;
    private RobotSettingPanel robotPanel;
    private PrivacySettingPanel privacyPanel;
    private ClearCachePanel clearCachePanel;
    private SettingNavItem appearanceLabel;
    private JLabel closeLabel;


    private JLabel selectedLabel;

    public static final String CHANGE_AVATAR = "CHANGE_AVATAR";
    public static final String CHANGE_PASSWORD = "CHANGE_PASSWORD";
    public static final String ME = "ME";
    public static final String ABOUT = "ABOUT";
    public static final String CLEAR_CHACE = "CLEAR_CHACE";
    public static final String ROBOT = "ROBOT";
    public static final String PRIVACY = "PRIVACY";
    private AppearancePanel appearancePanel;

    private final CardLayout cardLayout = new CardLayout();

    /**
     * 导航项集合，用于切换选中态
     */
    private final ArrayList<SettingNavItem> navItems = new ArrayList<>();


    public static final int DIALOG_WIDTH = 620;
    public static final int DIALOG_HEIGHT = 540;
    /**
     * 顶部标题栏高度
     */
    private static final int HEADER_HEIGHT = 44;
    /**
     * 左侧导航栏固定宽度
     */
    private static final int NAV_WIDTH = 180;
    /**
     * 导航项行高
     */
    private static final int NAV_ITEM_HEIGHT = 48;
    /**
     * 导航项左内边距
     */
    private static final int NAV_ITEM_INDENT = 14;
    /**
     * 导航图标尺寸
     */
    private static final int NAV_ICON_SIZE = 20;
    private Cursor handCursor;


    public SystemConfigDialog(Frame owner, boolean modal) {
        super(owner, modal);

        initComponents();
        initData();

        initView();
        setListeners();
    }

    private void initData() {

    }

    private void initComponents() {
        setUndecorated(true);
        setSize(DIALOG_WIDTH, DIALOG_HEIGHT);
        // 以主窗口的实际边界为基准居中：不再依赖 currentWindowWidth/Height 这类可能过期的字段，
        // 否则窗口最大化后仍按默认尺寸计算，弹框会偏到上方
        setLocationRelativeTo(MainFrame.getContext());

        getRootPane().setBorder(new LineBorder(Colors.DIALOG_BORDER));

        handCursor = new Cursor(Cursor.HAND_CURSOR);

        // 按钮组
        buttonPanel = new JPanel();
        buttonPanel.setLayout(new FlowLayout(FlowLayout.RIGHT, 0, 0));
        /*cancelButton = new RCButton("取消");
        cancelButton.setForeground(Colors.FONT_BLACK);*/
        okButton = new RCButton("关闭", Colors.MAIN_COLOR, Colors.MAIN_COLOR_DARKER, Colors.MAIN_COLOR_DARKER);
        okButton.setFont(FontUtil.getDefaultFont(14));
        okButton.setPreferredSize(new Dimension(88, 34));

        // 设置面板
        settingPanel = new JPanel();

        settingMenuPanel = new JPanel();
        settingAreaPanel = new JPanel();

        // 设置头像按钮
        changeAvatarLabel = createNavItem("更改头像", CHANGE_AVATAR,
                LineIcons.avatar(NAV_ICON_SIZE), LineIcons.avatarActive(NAV_ICON_SIZE));

        // 更改密码按钮
        changePasswordLabel = createNavItem("修改密码", CHANGE_PASSWORD,
                LineIcons.lock(NAV_ICON_SIZE), LineIcons.lockActive(NAV_ICON_SIZE));

        // "我" 按钮
        meLabel = createNavItem("我", ME,
                LineIcons.contacts(NAV_ICON_SIZE), LineIcons.contactsActive(NAV_ICON_SIZE));

        // 关于 按钮
        aboutLabel = createNavItem("关于", ABOUT,
                LineIcons.info(NAV_ICON_SIZE), LineIcons.infoActive(NAV_ICON_SIZE));

        // 清除缓存 按钮
        clearCacheLabel = createNavItem("清除缓存", CLEAR_CHACE,
                LineIcons.delete(NAV_ICON_SIZE), LineIcons.deleteActive(NAV_ICON_SIZE));

        // 聊天设置 按钮
        robotLabel = createNavItem("机器人设置", ROBOT,
                LineIcons.robot(NAV_ICON_SIZE), LineIcons.robotActive(NAV_ICON_SIZE));

        // 隐私设置 按钮
        privacyLabel = createNavItem("隐私设置", PRIVACY,
                LineIcons.shield(NAV_ICON_SIZE), LineIcons.shieldActive(NAV_ICON_SIZE));

        // 外观设置 按钮
        appearanceLabel = createNavItem("外观", APPEARANCE,
                LineIcons.sun(NAV_ICON_SIZE), LineIcons.sunActive(NAV_ICON_SIZE));

        //聊天设置 按钮
        robotPanel= new RobotSettingPanel();
        privacyPanel = new PrivacySettingPanel();
        // 外观设置面板
        appearancePanel = new AppearancePanel();
        // 更改头像面板
        changeAvatarPanel = new ChangeAvatarPanel();

        // 更改密码面板
        changePasswordPanel = new ChangePasswordPanel();

        // "我" 面板
        mePanel = new MePanel();

        // 关于面板
        aboutPanel = new AboutPanel();

        // 清除缓存面板
        clearCachePanel = new ClearCachePanel();

    }


    private void initView() {
        buttonPanel.setBackground(Colors.CARD_BACKGROUND);
        // 上方 1px 分隔线 + 左右内边距 16
        buttonPanel.setBorder(new CompoundBorder(new MatteBorder(1, 0, 0, 0, Colors.LIGHT_GRAY),
                new EmptyBorder(10, 16, 12, 16)));
        buttonPanel.add(okButton);

        settingPanel.setLayout(new BorderLayout());
        settingPanel.add(createHeader(), BorderLayout.NORTH);
        settingPanel.add(createNavPanel(), BorderLayout.WEST);
        settingPanel.add(createContentPanel(), BorderLayout.CENTER);

        add(settingPanel, BorderLayout.CENTER);
        add(buttonPanel, BorderLayout.SOUTH);

        selectedLabel(meLabel);
    }

    /**
     * 顶部标题栏：标题 + 右侧关闭按钮，底部 1px 分隔线
     */
    private JPanel createHeader() {
        JPanel header = new JPanel(new BorderLayout());
        header.setBackground(Colors.CARD_BACKGROUND);
        header.setPreferredSize(new Dimension(0, HEADER_HEIGHT));
        header.setBorder(new MatteBorder(0, 0, 1, 0, Colors.LIGHT_GRAY));

        JLabel title = new JLabel("设置");
        title.setFont(FontUtil.getDefaultFont(16, Font.BOLD));
        title.setForeground(Colors.TEXT_PRIMARY);
        title.setBorder(new EmptyBorder(0, 20, 0, 0));

        closeLabel = new JLabel(LineIcons.close(18));
        closeLabel.setCursor(handCursor);
        closeLabel.setToolTipText("关闭");
        closeLabel.setBorder(new EmptyBorder(0, 12, 0, 16));

        header.add(title, BorderLayout.WEST);
        header.add(closeLabel, BorderLayout.EAST);
        return header;
    }

    /**
     * 左侧导航：固定宽度、右侧 1px 分隔线、顶部留 8px
     */
    private JPanel createNavPanel() {
        settingMenuPanel.setLayout(new BorderLayout());
        settingMenuPanel.setBackground(Colors.CARD_BACKGROUND);
        settingMenuPanel.setPreferredSize(new Dimension(NAV_WIDTH, 0));
        settingMenuPanel.setBorder(new MatteBorder(0, 0, 0, 1, Colors.LIGHT_GRAY));

        JPanel navList = new JPanel();
        navList.setLayout(new BoxLayout(navList, BoxLayout.Y_AXIS));
        navList.setOpaque(false);
        navList.setBorder(new EmptyBorder(8, 0, 0, 0));

        navList.add(meLabel);
        navList.add(changeAvatarLabel);
        navList.add(changePasswordLabel);
        navList.add(clearCacheLabel);
        navList.add(robotLabel);
        navList.add(privacyLabel);
        navList.add(appearanceLabel);
        navList.add(aboutLabel);

        settingMenuPanel.add(navList, BorderLayout.NORTH);
        return settingMenuPanel;
    }

    /**
     * 右侧内容区：与导航栏留出 20px 内边距，卡片切换由 CardLayout 负责
     */
    private JPanel createContentPanel() {
        settingAreaPanel.setLayout(cardLayout);
        settingAreaPanel.setOpaque(false);
        settingAreaPanel.add(mePanel, ME);
        settingAreaPanel.add(changeAvatarPanel, CHANGE_AVATAR);
        settingAreaPanel.add(changePasswordPanel, CHANGE_PASSWORD);
        settingAreaPanel.add(aboutPanel, ABOUT);
        settingAreaPanel.add(robotPanel, ROBOT);
        settingAreaPanel.add(privacyPanel, PRIVACY);
        settingAreaPanel.add(appearancePanel, APPEARANCE);
        settingAreaPanel.add(clearCachePanel, CLEAR_CHACE);

        JPanel contentPanel = new JPanel(new BorderLayout());
        contentPanel.setBackground(Colors.WINDOW_BACKGROUND);
        contentPanel.setBorder(new EmptyBorder(20, 20, 20, 20));
        contentPanel.add(settingAreaPanel, BorderLayout.CENTER);
        return contentPanel;
    }

    private SettingNavItem createNavItem(String text, String cardName, Icon normalIcon, Icon activeIcon) {
        SettingNavItem item = new SettingNavItem(text, cardName, normalIcon, activeIcon);
        navItems.add(item);
        return item;
    }

    private void setListeners() {
        okButton.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                dispose();

                super.mouseClicked(e);
            }
        });

        closeLabel.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                dispose();

                super.mouseClicked(e);
            }
        });

        // 导航项点击：切换选中态并展示对应卡片
        MouseAdapter itemMouseListener = new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                SettingNavItem source = (SettingNavItem) e.getSource();

                if (source != selectedLabel) {
                    selectedLabel(source);
                    cardLayout.show(settingAreaPanel, source.getCardName());
                }

                super.mouseClicked(e);
            }
        };

        for (SettingNavItem item : navItems) {
            item.addMouseListener(itemMouseListener);
        }
    }

    private void selectedLabel(JLabel label) {
        selectedLabel = label;

        for (SettingNavItem item : navItems) {
            item.setActive(item == label);
        }
    }

    @Override
    public void dispose() {
        removeAllListenersRecursively(this);
        super.dispose();
    }

    public void removeAllListenersRecursively(Component comp) {
        if (comp instanceof Container) {
            for (Component child : ((Container) comp).getComponents()) {
                removeAllListenersRecursively(child);
            }
        }

        // 示例：移除常见的几种监听器（可扩展）
        if (comp instanceof JComponent jc  ) {
            for (MouseListener ml : jc.getMouseListeners()) {
                jc.removeMouseListener(ml);
            }
            for (KeyListener kl : jc.getKeyListeners()) {
                jc.removeKeyListener(kl);
            }
            for (FocusListener fl : jc.getFocusListeners()) {
                jc.removeFocusListener(fl);
            }
            for (FocusListener fl : jc.getFocusListeners()) {
                jc.removeFocusListener(fl);
            }
            // ... 其他类型监听器根据需要添加
        }
    }

    /**
     * 左侧导航项：整行 180×48，选中/悬浮时绘制圆角背景块，图标随选中态换色。
     */
    private static class SettingNavItem extends JLabel {

        /**
         * 圆角背景块圆角半径
         */
        private static final int ARC = 8;

        /**
         * 圆角背景块左右留白，避免贴住导航栏边缘
         */
        private static final int HIGHLIGHT_INSET = 6;

        /**
         * 对应的 CardLayout 卡片名
         */
        private final String cardName;

        private final Icon normalIcon;

        private final Icon activeIcon;

        private boolean active;

        private boolean hover;

        SettingNavItem(String text, String cardName, Icon normalIcon, Icon activeIcon) {
            super(text, normalIcon, SwingConstants.LEADING);
            this.cardName = cardName;
            this.normalIcon = normalIcon;
            this.activeIcon = activeIcon;

            setOpaque(false);
            setFont(FontUtil.getDefaultFont(16));
            setForeground(Colors.TEXT_PRIMARY);
            setIconTextGap(10);
            setVerticalAlignment(SwingConstants.CENTER);
            setBorder(new EmptyBorder(0, NAV_ITEM_INDENT, 0, 6));
            setCursor(new Cursor(Cursor.HAND_CURSOR));
            setPreferredSize(new Dimension(NAV_WIDTH, NAV_ITEM_HEIGHT));
            setMinimumSize(new Dimension(NAV_WIDTH, NAV_ITEM_HEIGHT));
            setMaximumSize(new Dimension(Integer.MAX_VALUE, NAV_ITEM_HEIGHT));
            setAlignmentX(LEFT_ALIGNMENT);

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

        String getCardName() {
            return cardName;
        }

        /**
         * 选中态：主色文字 + 主色图标 + 圆角背景块
         */
        void setActive(boolean active) {
            if (this.active == active) {
                return;
            }
            this.active = active;
            setForeground(active ? Colors.MAIN_COLOR : Colors.TEXT_PRIMARY);
            setIcon(active ? activeIcon : normalIcon);
            repaint();
        }

        @Override
        protected void paintComponent(Graphics g) {
            if (active || hover) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(Colors.ITEM_SELECTED_LIGHT);
                g2.fillRoundRect(HIGHLIGHT_INSET, 0, getWidth() - HIGHLIGHT_INSET * 2, getHeight() - 1, ARC, ARC);
                g2.dispose();
            }
            super.paintComponent(g);
        }
    }
}