package cn.shu.wechat.swing.adapter.contacts;

import cn.shu.wechat.swing.adapter.ListItemViewHolder;
import cn.shu.wechat.swing.components.Colors;
import cn.shu.wechat.utils.FontUtil;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.awt.event.MouseListener;

/**
 * 联系人列表项，行高、内边距与悬浮/选中态与会话列表保持一致。
 *
 * @author 舒新胜
 */
public class ContactsItemViewHolder extends ListItemViewHolder {

    public JLabel avatar = new JLabel();
    public JLabel roomName = new JLabel();
    public MouseListener mouseListener;

    public ContactsItemViewHolder() {
        initComponents();
        initView();
    }

    private void initComponents() {
        avatar.setVerticalAlignment(SwingConstants.CENTER);

        roomName.setFont(FontUtil.getDefaultFont(16));
        roomName.setForeground(Colors.TEXT_PRIMARY);
        // 联系人名可能很长，允许被压缩，避免撑破行宽
        roomName.setMinimumSize(new Dimension(0, 0));
    }

    private void initView() {
        setLayout(new BorderLayout());

        JPanel centerPanel = new JPanel(new BorderLayout());
        centerPanel.setOpaque(false);
        centerPanel.setBorder(new EmptyBorder(0, CONTENT_INSET_LEFT, 0, 8));
        centerPanel.add(roomName, BorderLayout.CENTER);

        add(avatar, BorderLayout.WEST);
        add(centerPanel, BorderLayout.CENTER);
    }
}