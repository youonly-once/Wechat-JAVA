package cn.shu.wechat.swing.panels;

import cn.shu.wechat.api.ContactsTools;
import cn.shu.wechat.core.Core;
import cn.shu.wechat.entity.Contacts;
import cn.shu.wechat.swing.components.Colors;
import cn.shu.wechat.swing.components.GBC;
import cn.shu.wechat.swing.components.LineIcons;
import cn.shu.wechat.swing.components.UserInfoPopup;
import cn.shu.wechat.swing.listener.AbstractMouseListener;
import cn.shu.wechat.swing.panels.chat.ChatMembersPanel;
import cn.shu.wechat.swing.panels.chat.ChatPanel;
import cn.shu.wechat.utils.FontUtil;
import cn.shu.wechat.utils.HtmlTextUtil;
import cn.shu.wechat.utils.IconUtil;

import javax.swing.*;
import javax.swing.border.CompoundBorder;
import javax.swing.border.EmptyBorder;
import javax.swing.border.MatteBorder;
import java.awt.*;
import java.awt.event.MouseEvent;
import java.awt.event.MouseListener;

/**
 * 聊天/资料页顶部标题栏。
 * 窗口级的最小化、最大化、关闭已统一交给 {@link cn.shu.wechat.swing.frames.WindowTitleBar}，
 * 这里只负责当前会话名称、加载状态与群成员开关。
 *
 * @author 舒新胜
 * @date 17-5-30
 */
public class TitlePanel extends ParentAvailablePanel {

    /**
     * 标题栏高度，与窗口标题栏保持一致
     */
    private static final int HEIGHT = 46;

    /**
     * 群成员开关箭头尺寸
     */
    private static final int ARROW_SIZE = 18;

    private JLabel titleLabel;
    private JLabel statusLabel;

    /**
     * 与右侧状态文字等宽的左侧占位，保证标题真正居中
     */
    private final JLabel statusFiller = new JLabel();

    private String roomId;

    public TitlePanel(JPanel parent) {
        super(parent);
        initComponents();
        setListeners();
        initView();
    }
    public TitlePanel(JPanel parent,String roomId) {
        super(parent);
        this.roomId = roomId;
        initComponents();
        setListeners();
        initView();
    }

    private void setListeners() {
        MouseListener mouseListener = new AbstractMouseListener() {
            @Override
            public void mouseReleased(MouseEvent e) {
                if (!ContactsTools.isRoomContact(roomId)) {
                    Contacts contacts = Core.getMemberMap().get(roomId);
                    UserInfoPopup instance = UserInfoPopup.getInstance();
                    instance.setContacts(contacts);
                    instance.show(e.getComponent(), e.getX(), e.getY());
                }else {
                    ChatMembersPanel roomMemberPanel = ((ChatPanel) getParentPanel()).getChatMembersPanel();
                    if (roomMemberPanel.isVisible()) {
                        roomMemberPanel.setVisibleAndUpdateUI(false);
                        updateArrow(false);
                    } else {
                        roomMemberPanel.setVisibleAndUpdateUI(true);
                        updateArrow(true);
                    }
                }
            }
        };

        titleLabel.addMouseListener(mouseListener);
    }

    /**
     * 更新标题栏的展开箭头：展开为向上，收起为向下
     *
     * @param expanded 群成员面板是否展开
     */
    private void updateArrow(boolean expanded) {
        titleLabel.setIcon(expanded ? LineIcons.chevronUp(ARROW_SIZE) : LineIcons.chevronDown(ARROW_SIZE));
    }

    /**
     * 让左侧占位与右侧状态文字等宽，使中间标题保持居中
     */
    private void balanceTitleCentering() {
        statusFiller.setPreferredSize(new Dimension(statusLabel.getPreferredSize().width, 1));
        revalidate();
        repaint();
    }

    /**
     * 隐藏群成员面板
     */
    public void hideRoomMembersPanel() {
        JPanel roomMemberPanel = ((ChatPanel) getParentPanel()).getChatMembersPanel();
        if (roomMemberPanel.isVisible()) {
            roomMemberPanel.setVisible(false);
            updateArrow(false);
        }
    }

    /**
     * 显示群成员面板
     */
    public void showRoomMembersPanel() {
        JPanel roomMemberPanel = ((ChatPanel) getParentPanel()).getChatMembersPanel();
        roomMemberPanel.setVisible(true);
        updateArrow(true);
    }


    private void initComponents() {
        statusLabel = new JLabel("加载中...");
        statusLabel.setFont(FontUtil.getDefaultFont(20));
        statusLabel.setForeground(Colors.TEXT_SECONDARY);
        statusLabel.setHorizontalAlignment(SwingConstants.RIGHT);
        statusLabel.setIcon(IconUtil.getIcon(this, "/image/transparent.png"));
        statusLabel.setVisible(true);

        statusFiller.setOpaque(false);

        titleLabel = new JLabel("微信");
        titleLabel.setFont(FontUtil.getDefaultFont(20,Font.BOLD));
        titleLabel.setForeground(Colors.TEXT_PRIMARY);
        titleLabel.setHorizontalAlignment(SwingConstants.CENTER);
        // 箭头作为标签图标显示在文字左侧，一个标签同时承载图标和标题
        titleLabel.setHorizontalTextPosition(SwingConstants.RIGHT);
        titleLabel.setIconTextGap(4);
        titleLabel.setCursor(new Cursor(Cursor.HAND_CURSOR));
    }

    private void initView() {
        setLayout(new GridBagLayout());
        // 与会话列表取同一底色，避免顶部出现一块比两侧更白的横条
        setBackground(Colors.LEFT_WINDOW_BACKGROUND);
        setBorder(new CompoundBorder(
                new MatteBorder(0, 0, 1, 0, Colors.LIGHT_GRAY),
                new EmptyBorder(0, 16, 0, 12)));
        setPreferredSize(new Dimension(0, HEIGHT));
        setMaximumSize(new Dimension(Integer.MAX_VALUE, HEIGHT));

        // 左右两侧等宽：左侧占位镜像右侧状态文字，中间标题才能落在正中
        add(statusFiller, new GBC(0, 0).setFill(GBC.HORIZONTAL).setWeight(1, 1));
        add(titleLabel, new GBC(1, 0).setFill(GBC.NONE).setWeight(0, 1).setAnchor(GBC.CENTER));
        add(statusLabel, new GBC(2, 0).setFill(GBC.NONE).setWeight(1, 1)
                .setAnchor(GBC.EAST).setInsets(0, 12, 0, 0));

        balanceTitleCentering();
    }


    public void updateRoomTitle(String title) {
        // 会话名/群名来自接口，可能残留 HTML 表情片段，显示前统一净化
        this.titleLabel.setText(HtmlTextUtil.toDisplayText(title));
        // 只有群聊能展开成员面板，单聊不显示箭头
        if (ContactsTools.isRoomContact(roomId)) {
            updateArrow(false);
        } else {
            this.titleLabel.setIcon(null);
        }
    }

    public void showAppTitle() {
        this.titleLabel.setText("微信");
        // 非会话场景没有可展开的群成员，去掉箭头
        this.titleLabel.setIcon(null);
    }

    /**
     * 显示状态栏
     *
     * @param text 状态文字
     */
    public void showStatusLabel(String text) {
        statusLabel.setIcon(IconUtil.getIcon(this, "/image/loading_small.gif"));
        this.statusLabel.setText(text);
        balanceTitleCentering();
    }


    /**
     * 隐藏状态栏
     */
    public void hideStatusLabel() {
        statusLabel.setIcon(IconUtil.getIcon(this, "/image/transparent.png"));
        this.statusLabel.setText("");
        balanceTitleCentering();
    }
}