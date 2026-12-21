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
 * Created by 舒新胜 on 17-6-22.
 */
public class SearchResultMessageViewHolder extends SearchResultItemViewHolder {
    public JLabel avatar = new JLabel();
    public HtmlJLabel roomName = new HtmlJLabel();
    public HighLightLabel brief = new HighLightLabel();
    public JPanel nameBrief = new JPanel();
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
    }

    private void initView() {
        setLayout(new BorderLayout());

        nameBrief.setLayout(new BorderLayout());
        nameBrief.setOpaque(false);
        nameBrief.add(roomName, BorderLayout.CENTER);

        // 文字区上下 10、左 10、右 8，与会话列表完全一致
        JPanel centerPanel = new JPanel();
        centerPanel.setOpaque(false);
        centerPanel.setLayout(new BoxLayout(centerPanel, BoxLayout.Y_AXIS));
        centerPanel.setBorder(new EmptyBorder(10, CONTENT_INSET_LEFT, 10, 8));
        centerPanel.add(nameBrief);
        centerPanel.add(Box.createVerticalStrut(2));
        centerPanel.add(brief);

        JPanel rightPanel = new JPanel(new BorderLayout());
        rightPanel.setOpaque(false);
        rightPanel.setBorder(new EmptyBorder(10, 6, 7, 0));
        rightPanel.add(time, BorderLayout.NORTH);

        add(avatar, BorderLayout.WEST);
        add(centerPanel, BorderLayout.CENTER);
        add(rightPanel, BorderLayout.EAST);
    }
}