package cn.shu.wechat.swing.panels.left;

import cn.shu.wechat.core.Core;
import cn.shu.wechat.entity.Contacts;
import cn.shu.wechat.swing.components.Colors;
import cn.shu.wechat.swing.components.GBC;
import cn.shu.wechat.swing.components.message.MainOperationPopupMenu;
import cn.shu.wechat.swing.frames.MainFrame;
import cn.shu.wechat.swing.frames.SystemConfigDialog;
import cn.shu.wechat.swing.label.CornerMarkJLabel;
import cn.shu.wechat.swing.media.HeadLoadingSwingWorker;
import cn.shu.wechat.swing.panels.ParentAvailablePanel;
import cn.shu.wechat.swing.panels.RightPanel;
import cn.shu.wechat.swing.panels.UserInfoPanel;
import cn.shu.wechat.swing.panels.left.tabcontent.ContactsPanel;
import cn.shu.wechat.swing.panels.left.tabcontent.RoomsPanel;
import cn.shu.wechat.utils.AvatarUtil;
import cn.shu.wechat.utils.IconUtil;
import lombok.Getter;

import javax.swing.*;
import javax.swing.border.MatteBorder;
import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.HashSet;
import java.util.Set;

/**
 * 应用最左侧的导航栏。
 * 自上而下依次为：头像、聊天、联系人、公众号、折叠的群聊、头像菜单。
 * 聊天视图只显示群组、特殊账号、普通用户；公众号视图只显示公众号；折叠的群聊视图只显示折叠的群聊会话。
 *
 * @author 舒新胜
 * @date 17-5-29
 */
public class TabOperationPanel extends ParentAvailablePanel {

    /**
     * 导航栏宽度
     */
    public static final int WIDTH = 50;

    /**
     * 导航按钮图标尺寸
     */
    private static final int NAV_ICON_SIZE = -1;

    /**
     * 会话列表视图
     */
    private enum RoomView {
        /**
         * 日常聊天：群组、特殊账号、普通用户
         */
        CHAT,
        /**
         * 公众号
         */
        PUBLIC,
    }

    @Getter
    private final static Set<Contacts.ContactsType> visibleTypes = new HashSet<>();

    @Getter
    private CornerMarkJLabel chatLabel;
    private JLabel contactsLabel;
    private JLabel publicLabel;
    private JLabel avatar;
    private JLabel avatarMenuButton;

    private ImageIcon chatIconActive;
    private ImageIcon chatIconNormal;
    private ImageIcon contactIconNormal;
    private ImageIcon contactIconActive;
    private ImageIcon publicIcon;
    private ImageIcon publicIconActive;

    private MainOperationPopupMenu mainOperationPopupMenu;

    /**
     * 当前会话视图
     */
    private RoomView currentView = RoomView.CHAT;

    /**
     * 是否停留在联系人页面
     */
    private boolean contactsActive;

    @Getter
    private static TabOperationPanel context;
    private final LeftPanel parent;

    public TabOperationPanel(LeftPanel parent) {
        super(parent);
        this.parent = parent;
        context = this;

        initComponents();
        initDefaultView();
        setListeners();
        initView();
    }

    private void initComponents() {
        Cursor handCursor = new Cursor(Cursor.HAND_CURSOR);

        // 头像，点击打开设置
        avatar = new JLabel();
        new HeadLoadingSwingWorker(avatar, Core.getUserSelf().getUsername()).loadAvatar();
        avatar.setPreferredSize(new Dimension(AvatarUtil.NORMAL_AVATAR_SIZE, AvatarUtil.NORMAL_AVATAR_SIZE));
        // 头像实际尺寸小于占位尺寸时居中绘制，否则 JLabel 默认靠左会让左右留白不均
        avatar.setHorizontalAlignment(JLabel.CENTER);
        avatar.setVerticalAlignment(JLabel.CENTER);
        avatar.setCursor(handCursor);

        // 头像菜单按钮
        avatarMenuButton = new JLabel();
        avatarMenuButton.setIcon(IconUtil.getIcon(this, "/image/menu.png", NAV_ICON_SIZE, NAV_ICON_SIZE));
        avatarMenuButton.setCursor(handCursor);

        // 聊天
        chatIconActive = IconUtil.getIcon(this, "/image/chat_active_new.png", NAV_ICON_SIZE, NAV_ICON_SIZE);
        chatIconNormal = IconUtil.getIcon(this, "/image/chat_normal_new.png", NAV_ICON_SIZE, NAV_ICON_SIZE);
        chatLabel = new CornerMarkJLabel();
        chatLabel.setIcon(chatIconActive);
        chatLabel.setHorizontalAlignment(JLabel.CENTER);
        chatLabel.setCursor(handCursor);

        // 联系人
        contactIconNormal = IconUtil.getIcon(this, "/image/contact_normal_new.png", NAV_ICON_SIZE, NAV_ICON_SIZE);
        contactIconActive = IconUtil.getIcon(this, "/image/contacts_active_new.png", NAV_ICON_SIZE, NAV_ICON_SIZE);
        contactsLabel = new JLabel(contactIconNormal);
        contactsLabel.setHorizontalAlignment(JLabel.CENTER);
        contactsLabel.setCursor(handCursor);

        // 公众号
        publicIcon = IconUtil.getIcon(this, "/image/public_contacts_normal.png", NAV_ICON_SIZE, NAV_ICON_SIZE);
        publicIconActive = IconUtil.getIcon(this, "/image/public_contacts_active.png", NAV_ICON_SIZE, NAV_ICON_SIZE);
        publicLabel = new JLabel(publicIcon);
        publicLabel.setHorizontalAlignment(JLabel.CENTER);
        publicLabel.setCursor(handCursor);

        mainOperationPopupMenu = new MainOperationPopupMenu();
    }

    /**
     * 启动时默认停留在日常聊天视图
     */
    private void initDefaultView() {
        applyView(RoomView.CHAT);
        refreshNavIcons();
    }

    private void setListeners() {
        avatar.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseReleased(MouseEvent e) {
                if (e.getButton() == MouseEvent.BUTTON1) {
                    SystemConfigDialog dialog = new SystemConfigDialog(MainFrame.getContext(), true);
                    dialog.setVisible(true);
                }
            }
        });

        avatarMenuButton.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseReleased(MouseEvent e) {
                if (e.getButton() == MouseEvent.BUTTON1) {
                    // 菜单在底部，向上展开并与按钮底部对齐
                    int popupHeight = mainOperationPopupMenu.getPreferredSize().height;
                    mainOperationPopupMenu.show(avatarMenuButton, avatarMenuButton.getWidth() + 6,
                            avatarMenuButton.getHeight() - popupHeight);
                }
            }
        });

        chatLabel.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                switchView(RoomView.CHAT);
            }
        });
        publicLabel.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                switchView(RoomView.PUBLIC);
            }
        });
        contactsLabel.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                switchToContacts();
            }
        });
    }

    private void initView() {
        setLayout(new GridBagLayout());
        setBackground(Colors.SIDE_BAR_BACKGROUND);
        setBorder(new MatteBorder(0, 0, 0, 1, Colors.SCROLL_BAR_TRACK_LIGHT));

        add(avatar, new GBC(0, 0).setFill(GBC.NONE).setWeight(1, 0).setAnchor(GBC.CENTER).setInsets(16, 0, 12, 0));
        add(chatLabel, new GBC(0, 1).setFill(GBC.NONE).setWeight(1, 0).setAnchor(GBC.CENTER).setInsets(6, 0, 6, 0));
        add(contactsLabel, new GBC(0, 2).setFill(GBC.NONE).setWeight(1, 0).setAnchor(GBC.CENTER).setInsets(6, 0, 6, 0));

        // 联系人下侧与类型视图之间的分隔线
        JSeparator separator = new JSeparator();
        separator.setPreferredSize(new Dimension(40, 1));
        separator.setForeground(Colors.SCROLL_BAR_TRACK_LIGHT);
        add(separator, new GBC(0, 3).setFill(GBC.NONE).setWeight(1, 0).setAnchor(GBC.CENTER).setInsets(10, 0, 8, 0));

        add(publicLabel, new GBC(0, 4).setFill(GBC.NONE).setWeight(1, 0).setAnchor(GBC.CENTER).setInsets(6, 0, 6, 0));

        add(Box.createVerticalGlue(), new GBC(0, 6).setFill(GBC.BOTH).setWeight(1, 1));
        // 头像菜单固定在导航栏最底部
        add(avatarMenuButton, new GBC(0, 7).setFill(GBC.NONE).setWeight(1, 0)
                .setAnchor(GBC.CENTER).setInsets(10, 0, 16, 0));
    }

    /**
     * 应用指定会话视图的筛选条件
     */
    private void applyView(RoomView view) {
        currentView = view;
        visibleTypes.clear();
        switch (view) {
            case PUBLIC -> {
                visibleTypes.add(Contacts.ContactsType.PUBLIC_USER);
            }
            case CHAT -> {
                visibleTypes.add(Contacts.ContactsType.GROUP_USER);
                visibleTypes.add(Contacts.ContactsType.SPECIAL_USER);
                visibleTypes.add(Contacts.ContactsType.ORDINARY_USER);
            }
            default -> {
            }
        }
    }

    /**
     * 切换会话视图：应用筛选并回到聊天页面
     */
    private void switchView(RoomView view) {
        applyView(view);
        contactsActive = false;
        refreshNavIcons();
        showChatPanel();
        RoomsPanel.getContext().setVisibleByType(visibleTypes);
    }

    /**
     * 切换到联系人页面
     */
    private void switchToContacts() {
        contactsActive = true;
        refreshNavIcons();
        parent.getListPanel().showPanel(LeftPanel.CONTACTS);
        RightPanel.getContext().show(RightPanel.USER_INFO);
        UserInfoPanel.getContext().setContacts(Core.getUserSelf());
        // 数据刷新放到切换完成之后，避免异步重建列表干扰本次卡片切换
        SwingUtilities.invokeLater(() -> ContactsPanel.getContext().notifyDataSetChangedEdt());
    }

    /**
     * 切换到聊天列表，并恢复日常聊天视图。
     * 供聊天按钮与外部打开会话时调用。
     */
    public void switchToChatLabel() {
        switchView(RoomView.CHAT);
    }

    /**
     * 只做聊天页切换，不改动会话视图
     */
    private void showChatPanel() {
        parent.getListPanel().showPanel(LeftPanel.CHAT);
        RightPanel.getContext().show(RightPanel.CHAT_ROOM);
    }

    /**
     * 按当前视图与联系人状态刷新导航图标
     */
    private void refreshNavIcons() {
        boolean inChat = !contactsActive;
        chatLabel.setIcon(inChat && currentView == RoomView.CHAT ? chatIconActive : chatIconNormal);
        contactsLabel.setIcon(contactsActive ? contactIconActive : contactIconNormal);
        publicLabel.setIcon(inChat && currentView == RoomView.PUBLIC ? publicIconActive : publicIcon);
    }



}
