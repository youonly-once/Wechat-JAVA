package cn.shu.wechat.swing.adapter.room;

import cn.shu.wechat.swing.adapter.ViewHolder;
import cn.shu.wechat.swing.components.Colors;
import cn.shu.wechat.utils.FontUtil;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;

/**
 * 群成员条中的单个成员格子：上方头像，下方昵称。
 * 头像与昵称都水平居中，昵称只占一行，超宽时由 JLabel 自动截断为省略号。
 *
 * Created by 舒新胜 on 07/06/2017.
 */
public class RoomMembersItemViewHolder extends ViewHolder {
    /**
     * 头像展示尺寸
     */
    public static final int AVATAR_SIZE = 40;
    /**
     * 格子宽度，成员条按该宽度自动换行
     */
    public static final int CELL_WIDTH = 60;
    /**
     * 格子高度：头像 + 间距 + 一行昵称
     */
    public static final int CELL_HEIGHT = 74;

    public JLabel avatar = new JLabel();
    public JLabel roomName = new JLabel();

    public RoomMembersItemViewHolder() {
        initView();
    }

    private void initView() {
        setPreferredSize(new Dimension(CELL_WIDTH, CELL_HEIGHT));
        setBackground(Colors.LEFT_WINDOW_BACKGROUND);
        setOpaque(true);
        setLayout(new BorderLayout(0, 0));

        avatar.setHorizontalAlignment(SwingConstants.CENTER);
        avatar.setVerticalAlignment(SwingConstants.CENTER);
        avatar.setPreferredSize(new Dimension(AVATAR_SIZE, AVATAR_SIZE));

        roomName.setFont(FontUtil.getDefaultFont(13));
        roomName.setForeground(Colors.TEXT_SECONDARY);
        roomName.setHorizontalAlignment(SwingConstants.CENTER);
        roomName.setVerticalAlignment(SwingConstants.TOP);
        // 昵称与头像之间留一点空隙，避免文字贴着头像
        roomName.setBorder(new EmptyBorder(5, 2, 0, 2));

        add(avatar, BorderLayout.NORTH);
        add(roomName, BorderLayout.CENTER);
    }
}