package cn.shu.wechat.swing.frames;

import cn.shu.wechat.swing.components.*;
import cn.shu.wechat.swing.panels.MePanel;
import cn.shu.wechat.swing.panels.setting.*;
import cn.shu.wechat.utils.FontUtil;

import javax.swing.*;
import javax.swing.border.LineBorder;
import java.awt.*;
import java.awt.event.*;

/**
 * Created by 舒新胜 on 07/06/2017.
 */
public class SystemConfigDialog extends JDialog {

    private JPanel buttonPanel;
    //private JButton cancelButton;
    private JButton okButton;

    private JPanel settingPanel;
    private JPanel settingMenuPanel;
    private JPanel settingAreaPanel;
    private JLabel changeAvatarLabel;
    private JLabel changePasswordLabel;
    private JLabel meLabel;
    private JLabel aboutLabel;
    private JLabel clearCacheLabel;
    private JLabel robotLabel;
    private JLabel privacyLabel;
    public static final String APPEARANCE = "APPEARANCE";

    private ChangeAvatarPanel changeAvatarPanel;
    private ChangePasswordPanel changePasswordPanel;
    private MePanel mePanel;
    private AboutPanel aboutPanel;
    private RobotSettingPanel robotPanel;
    private PrivacySettingPanel privacyPanel;
    private ClearCachePanel clearCachePanel;
    private JLabel appearanceLabel;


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


    public static final int DIALOG_WIDTH = 580;
    public static final int DIALOG_HEIGHT = 500;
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
        int posX = MainFrame.getContext().getX();
        int posY = MainFrame.getContext().getY();

        posX = posX + (MainFrame.getContext().currentWindowWidth - DIALOG_WIDTH) / 2;
        posY = posY + (MainFrame.getContext().currentWindowHeight - DIALOG_HEIGHT) / 2;
        setBounds(posX, posY, DIALOG_WIDTH, DIALOG_HEIGHT);
        setUndecorated(true);

        getRootPane().setBorder(new LineBorder(Colors.DIALOG_BORDER));

        // 按钮组
        buttonPanel = new JPanel();
        buttonPanel.setLayout(new FlowLayout(FlowLayout.RIGHT, 10, 10));
        /*cancelButton = new RCButton("取消");
        cancelButton.setForeground(Colors.FONT_BLACK);*/
        okButton = new RCButton("关闭", Colors.MAIN_COLOR, Colors.MAIN_COLOR_DARKER, Colors.MAIN_COLOR_DARKER);
        okButton.setPreferredSize(new Dimension(75, 30));

        // 设置面板
        settingPanel = new JPanel();

        settingMenuPanel = new JPanel();
        settingAreaPanel = new JPanel();
        settingAreaPanel.setBorder(new RCBorder(RCBorder.LEFT, Colors.SCROLL_BAR_TRACK_LIGHT));


        handCursor = new Cursor(Cursor.HAND_CURSOR);

        // 设置头像按钮
        changeAvatarLabel = new JLabel("更改头像");
        processButtonLabel(changeAvatarLabel);

        // 更改密码按钮
        changePasswordLabel = new JLabel("修改密码");
        processButtonLabel(changePasswordLabel);

        // "我" 按钮
        meLabel = new JLabel("我");
        processButtonLabel(meLabel);

        // 关于 按钮
        aboutLabel = new JLabel("关于");
        processButtonLabel(aboutLabel);

        // 清除缓存 按钮
        clearCacheLabel = new JLabel("清除缓存");
        processButtonLabel(clearCacheLabel);

        // 聊天设置 按钮
        robotLabel = new JLabel("机器人设置");
        processButtonLabel(robotLabel);

        // 隐私设置 按钮
        privacyLabel = new JLabel("隐私设置");
        processButtonLabel(privacyLabel);

        // 外观设置 按钮
        appearanceLabel = new JLabel("外观");
        processButtonLabel(appearanceLabel);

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
        //buttonPanel.add(cancelButton, new GBC(0, 0).setWeight(1, 1).setInsets(15, 0, 0, 0));
        buttonPanel.add(okButton, new GBC(1, 0).setWeight(1, 1));

        settingPanel.setLayout(new GridBagLayout());
        settingPanel.add(settingMenuPanel, new GBC(0, 0).setWeight(1, 1).setFill(GBC.BOTH).setInsets(10, 0, 0, 0));
        settingPanel.add(settingAreaPanel, new GBC(1, 0).setWeight(6, 1).setFill(GBC.BOTH).setInsets(10, 0, 0, 0));

        settingMenuPanel.setLayout(new VerticalFlowLayout(VerticalFlowLayout.TOP, 0, 0, true, false));
        settingMenuPanel.add(meLabel);
        settingMenuPanel.add(changeAvatarLabel);
        settingMenuPanel.add(changePasswordLabel);
        settingMenuPanel.add(clearCacheLabel);
        settingMenuPanel.add(robotLabel);
        settingMenuPanel.add(privacyLabel);
        settingMenuPanel.add(appearanceLabel);
        settingMenuPanel.add(aboutLabel);

        settingAreaPanel.setLayout(cardLayout);
        settingAreaPanel.add(mePanel, ME);
        settingAreaPanel.add(changeAvatarPanel, CHANGE_AVATAR);
        settingAreaPanel.add(changePasswordPanel, CHANGE_PASSWORD);
        settingAreaPanel.add(aboutPanel, ABOUT);
        settingAreaPanel.add(robotPanel, ROBOT);
        settingAreaPanel.add(privacyPanel, PRIVACY);
        settingAreaPanel.add(appearancePanel, APPEARANCE);
        settingAreaPanel.add(clearCachePanel, CLEAR_CHACE);


        add(settingPanel, BorderLayout.CENTER);
        add(buttonPanel, BorderLayout.SOUTH);

        selectedLabel(meLabel);
    }

    private void setListeners() {
        okButton.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                dispose();

                super.mouseClicked(e);
            }
        });

        MouseAdapter itemMouseListener = new MouseAdapter() {
            @Override
            public void mouseEntered(MouseEvent e) {
                JLabel source = ((JLabel) e.getSource());
                if (source != selectedLabel) {
                    source.setBackground(Colors.ITEM_SELECTED_LIGHT);
                }
                super.mouseEntered(e);
            }

            @Override
            public void mouseExited(MouseEvent e) {
                JLabel source = ((JLabel) e.getSource());
                if (source != selectedLabel) {
                    source.setBackground(Colors.WINDOW_BACKGROUND);
                }
                super.mouseExited(e);
            }

            @Override
            public void mouseClicked(MouseEvent e) {
                JLabel source = ((JLabel) e.getSource());

                if (source != selectedLabel) {
                    selectedLabel(source);

                    if (source.getText().equals("更改头像")) {
                        cardLayout.show(settingAreaPanel, CHANGE_AVATAR);
                    } else if (source.getText().equals("修改密码")) {
                        cardLayout.show(settingAreaPanel, CHANGE_PASSWORD);
                    } else if (source.getText().equals("我")) {
                        cardLayout.show(settingAreaPanel, ME);
                    } else if (source.getText().equals("关于")) {
                        cardLayout.show(settingAreaPanel, ABOUT);
                    } else if (source.getText().equals("清除缓存")) {
                        cardLayout.show(settingAreaPanel, CLEAR_CHACE);
                    }else if (source.getText().equals("机器人设置")) {
                        cardLayout.show(settingAreaPanel, ROBOT);
                    }else if (source.getText().equals("隐私设置")) {
                        cardLayout.show(settingAreaPanel, PRIVACY);
                    } else if (source.getText().equals("外观")) {
                        cardLayout.show(settingAreaPanel, APPEARANCE);
                    }
                }


                super.mouseClicked(e);
            }
        };

        changeAvatarLabel.addMouseListener(itemMouseListener);
        changePasswordLabel.addMouseListener(itemMouseListener);
        meLabel.addMouseListener(itemMouseListener);
        aboutLabel.addMouseListener(itemMouseListener);
        robotLabel.addMouseListener(itemMouseListener);
        privacyLabel.addMouseListener(itemMouseListener);
        appearanceLabel.addMouseListener(itemMouseListener);
        clearCacheLabel.addMouseListener(itemMouseListener);
    }

    private void selectedLabel(JLabel label) {
        selectedLabel = label;

        for (Component component : settingMenuPanel.getComponents()) {
            component.setBackground(Colors.WINDOW_BACKGROUND);
        }

        label.setBackground(Colors.SCROLL_BAR_TRACK_LIGHT);
    }


    private void processButtonLabel(JLabel label) {
        label.setFont(FontUtil.getDefaultFont(13));
        label.setForeground(Colors.DARKER);
        label.setBorder(new RCBorder(RCBorder.BOTTOM, Colors.SHADOW));
        label.setHorizontalAlignment(SwingConstants.CENTER);
        label.setPreferredSize(new Dimension(50, 30));
        label.setCursor(handCursor);
        label.setOpaque(true);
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
}
