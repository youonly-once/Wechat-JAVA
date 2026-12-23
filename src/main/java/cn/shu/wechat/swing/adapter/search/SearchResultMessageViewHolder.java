package cn.shu.wechat.swing.adapter.search;

import cn.shu.wechat.swing.components.Colors;
import cn.shu.wechat.swing.components.HighLightLabel;
import cn.shu.wechat.swing.label.HtmlJLabel;
import cn.shu.wechat.utils.FontUtil;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;

/**
 * 搜索结果中的每一个消息项目。
 * 结构与会话列表一致：头像 + 左对齐文字区（发送人、摘要）+ 右侧时间。
 * 文字区用两行布局：第一行「发送人 + 时间」，第二行摘要跨满整行，
 * 摘要可以占用时间下方的空间，同时避免 GridBag 在宽度不足时把文字列压成 0 宽。
 * Created by 舒新胜 on 17-6-22.
 */
public class SearchResultMessageViewHolder extends SearchResultItemViewHolder {
    /**
     * 发送人与时间之间的间距，与会话列表一致（文字区右 8 + 时间区左 6）
     */
    private static final int NAME_TIME_GAP = 14;

    public JLabel avatar = new JLabel();
    public HtmlJLabel roomName = new HtmlJLabel();
    public HighLightLabel brief = new HighLightLabel();
    public JLabel time = new JLabel();

    public SearchResultMessageViewHolder() {
        initComponents();
        initView();
    }

    private void initComponents() {
        avatar.setVerticalAlignment(SwingConstants.CENTER);

        // 字号与会话列表对齐：发送人 16，摘要/时间 14
        roomName.setFont(FontUtil.getDefaultFont(16));
        roomName.setForeground(Colors.TEXT_PRIMARY);
        roomName.setMinimumSize(new Dimension(0, 0));

        brief.setForeground(Colors.DARK);
        brief.setFont(FontUtil.getDefaultFont(14));
        brief.setMinimumSize(new Dimension(0, 0));

        time.setForeground(Colors.TEXT_SECONDARY);
        time.setFont(FontUtil.getDefaultFont(14));
        // 时间在时间列内靠右摆放，左侧留出与发送人的间距
        time.setHorizontalAlignment(SwingConstants.RIGHT);
        time.setBorder(new EmptyBorder(0, NAME_TIME_GAP, 0, 0));
    }

    private void initView() {
        // 行高、左右内边距（左 14 / 右 12）由 ListItemViewHolder 统一提供，这里只负责行内结构。
        // 不能改用 GridBag 做外层布局：行宽不够时 GridBag 会把权重列压到最小宽度（发送人/摘要最小宽度为 0），
        // 导致整行只剩头像和时间。BorderLayout 下文字区始终拿到剩余宽度，只会裁剪不会消失。
        setLayout(new BorderLayout());
        add(avatar, BorderLayout.WEST);

        // 文字块第一行：发送人 + 时间；第二行：摘要跨满整行，可以排到时间下方
        JPanel nameRow = new JPanel(new BorderLayout());
        nameRow.setOpaque(false);
        nameRow.add(roomName, BorderLayout.CENTER);
        nameRow.add(time, BorderLayout.EAST);

        // 文字块：发送人/时间在上，摘要跨满整行在下。
        // 最大高度锁定为首选高度，配合上下 glue 才能整体垂直居中且行距不被拉伸
        JPanel textBlock = new JPanel(new BorderLayout(0, 2)) {
            @Override
            public Dimension getMaximumSize() {
                return new Dimension(Integer.MAX_VALUE, getPreferredSize().height);
            }
        };
        textBlock.setOpaque(false);
        textBlock.setAlignmentX(Component.LEFT_ALIGNMENT);
        textBlock.add(nameRow, BorderLayout.NORTH);
        textBlock.add(brief, BorderLayout.CENTER);

        // 文字块整体垂直居中：消息条目两行时上下各留 10 与会话列表一致；
        // 单行条目（搜索相关文件/联系人）只有发送人行，居中后才能和头像垂直对齐，不会比头像高出一截
        JPanel centerPanel = new JPanel();
        centerPanel.setOpaque(false);
        centerPanel.setLayout(new BoxLayout(centerPanel, BoxLayout.Y_AXIS));
        // 左侧 10 是头像与文字间距，右侧不留内边距，由行内边距统一控制
        centerPanel.setBorder(new EmptyBorder(0, CONTENT_INSET_LEFT, 0, 0));
        centerPanel.add(Box.createVerticalGlue());
        centerPanel.add(textBlock);
        centerPanel.add(Box.createVerticalGlue());

        add(centerPanel, BorderLayout.CENTER);
    }
}