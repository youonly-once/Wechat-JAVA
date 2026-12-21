package cn.shu.wechat.swing.adapter.contacts;

import cn.shu.wechat.swing.adapter.ViewHolder;
import cn.shu.wechat.swing.components.Colors;
import cn.shu.wechat.swing.components.RCBorder;
import cn.shu.wechat.utils.FontUtil;

import javax.swing.*;
import java.awt.*;
import java.awt.event.MouseListener;

/**
 * Created by 舒新胜 on 17-5-30.
 */
public class ContactsItemViewHolder extends ViewHolder {
    public JLabel avatar = new JLabel();
    public JLabel roomName = new JLabel();
    public MouseListener mouseListener;
    public static final int HEIGHT = 64;
    public ContactsItemViewHolder() {
        initComponents();
        initView();
    }

    private void initComponents() {
        setPreferredSize(new Dimension(100, HEIGHT));
        setBackground(Colors.WINDOW_BACKGROUND);
        setBorder(new RCBorder(RCBorder.BOTTOM, Colors.SCROLL_BAR_TRACK_LIGHT));
        setOpaque(true);
        setForeground(Colors.DARK);

        roomName.setFont(FontUtil.getDefaultFont(16));
        roomName.setForeground(Colors.DARK);
    }

    private void initView() {
        setLayout(new BorderLayout(5, 0));
        add(avatar, BorderLayout.WEST);
        add(roomName, BorderLayout.CENTER);
    }
}
