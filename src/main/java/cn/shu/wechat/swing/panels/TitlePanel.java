package cn.shu.wechat.swing.panels;

import cn.shu.wechat.swing.components.Colors;
import cn.shu.wechat.swing.components.GBC;
import cn.shu.wechat.swing.listener.AbstractMouseListener;
import cn.shu.wechat.swing.panels.chat.ChatMembersPanel;
import cn.shu.wechat.swing.panels.chat.ChatPanel;
import cn.shu.wechat.utils.FontUtil;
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

    private JPanel titlePanel;
    private JLabel titleLabel;
    private JLabel statusLabel;

    private JLabel roomInfoButton;

    public TitlePanel(JPanel parent) {
        super(parent);

        initComponents();
        setListeners();
        initView();
    }

    private void setListeners() {
        MouseListener mouseListener = new AbstractMouseListener() {
            @Override
            public void mouseReleased(MouseEvent e) {
                ChatMembersPanel roomMemberPanel = ((ChatPanel) getParentPanel()).getChatMembersPanel();
                if (roomMemberPanel.isVisible()) {
                    roomInfoButton.setIcon(IconUtil.getIcon(this, "/image/options.png"));
                    roomMemberPanel.setVisibleAndUpdateUI(false);
                } else {
                    roomInfoButton.setIcon(IconUtil.getIcon(this, "/image/options_restore.png"));
                    roomMemberPanel.setVisibleAndUpdateUI(true);
                }
            }
        };

        roomInfoButton.addMouseListener(mouseListener);
    }

    /**
     * 隐藏群成员面板
     */
    public void hideRoomMembersPanel() {
        JPanel roomMemberPanel = ((ChatPanel) getParentPanel()).getChatMembersPanel();
        if (roomMemberPanel.isVisible()) {
            roomInfoButton.setIcon(IconUtil.getIcon(this, "/image/options.png"));
            roomMemberPanel.setVisible(false);
        }
    }

    /**
     * 显示群成员面板
     */
    public void showRoomMembersPanel() {
        JPanel roomMemberPanel = ((ChatPanel) getParentPanel()).getChatMembersPanel();
        roomInfoButton.setIcon(IconUtil.getIcon(this, "/image/options_restore.png"));
        roomMemberPanel.setVisible(true);
    }


    private void initComponents() {
        titlePanel = new JPanel(new GridBagLayout());
        titlePanel.setOpaque(false);

        statusLabel = new JLabel("加载中...");
        statusLabel.setFont(FontUtil.getDefaultFont(13));
        statusLabel.setForeground(Colors.TEXT_SECONDARY);
        statusLabel.setHorizontalAlignment(SwingConstants.LEFT);
        statusLabel.setIcon(IconUtil.getIcon(this, "/image/transparent.png"));
        statusLabel.setVisible(true);


        roomInfoButton = new JLabel();
        roomInfoButton.setIcon(IconUtil.getIcon(this, "/image/options.png"));
        roomInfoButton.setHorizontalAlignment(JLabel.CENTER);
        roomInfoButton.setCursor(new Cursor(Cursor.HAND_CURSOR));
        roomInfoButton.setVisible(false);

        titleLabel = new JLabel("微信");
        titleLabel.setFont(FontUtil.getDefaultFont(16));
        titleLabel.setForeground(Colors.TEXT_PRIMARY);
    }

    private void initView() {
        setLayout(new BorderLayout());
        setBackground(Colors.CHAT_BACKGROUND_WHITE);
        setBorder(new CompoundBorder(
                new MatteBorder(0, 0, 1, 0, Colors.LIGHT_GRAY),
                new EmptyBorder(0, 16, 0, 12)));
        setPreferredSize(new Dimension(0, HEIGHT));
        setMaximumSize(new Dimension(Integer.MAX_VALUE, HEIGHT));

        titlePanel.add(titleLabel, new GBC(0, 0).setFill(GBC.HORIZONTAL).setWeight(0, 1).setAnchor(GBC.WEST));
        titlePanel.add(statusLabel, new GBC(1, 0).setFill(GBC.HORIZONTAL).setWeight(1, 1)
                .setAnchor(GBC.WEST).setInsets(0, 12, 0, 0));
        titlePanel.add(roomInfoButton, new GBC(2, 0).setFill(GBC.NONE).setWeight(0, 1)
                .setAnchor(GBC.EAST).setInsets(0, 8, 0, 0));

        add(titlePanel, BorderLayout.CENTER);
    }


    public void updateRoomTitle(String title) {
        this.titleLabel.setText(title);

        roomInfoButton.setVisible(true);

    }

    public void showAppTitle() {
        this.titleLabel.setText("微信");
        roomInfoButton.setVisible(false);
    }

    /**
     * 显示状态栏
     *
     * @param text 状态文字
     */
    public void showStatusLabel(String text) {
        statusLabel.setIcon(IconUtil.getIcon(this, "/image/loading_small.gif"));
        this.statusLabel.setText(text);
    }


    /**
     * 隐藏状态栏
     */
    public void hideStatusLabel() {
        statusLabel.setIcon(IconUtil.getIcon(this, "/image/transparent.png"));
        this.statusLabel.setText("");
    }
}