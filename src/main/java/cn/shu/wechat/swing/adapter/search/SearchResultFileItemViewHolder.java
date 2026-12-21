package cn.shu.wechat.swing.adapter.search;

import cn.shu.wechat.swing.components.Colors;
import cn.shu.wechat.swing.components.HighLightLabel;
import cn.shu.wechat.utils.FontUtil;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;

/**
 * 搜索结果中的每一个文件项目。
 * 结构与会话列表一致：头像 + 左对齐文字区（文件名、时间）+ 右侧文件大小。
 * Created by 舒新胜 on 17-6-22.
 */
public class SearchResultFileItemViewHolder extends SearchResultItemViewHolder {
    public JLabel avatar = new JLabel();
    public HighLightLabel name = new HighLightLabel(null, Colors.MAIN_COLOR);
    public JLabel size = new JLabel();
    public JLabel dateTime = new JLabel();

    public SearchResultFileItemViewHolder() {
        initComponents();
        initView();
    }

    private void initComponents() {
        avatar.setVerticalAlignment(SwingConstants.CENTER);

        // 字号与会话列表对齐：文件名 16，时间/大小 14
        name.setFont(FontUtil.getDefaultFont(16));
        name.setForeground(Colors.DARK);
        name.setVerticalAlignment(SwingConstants.CENTER);
        name.setMinimumSize(new Dimension(0, 0));

        dateTime.setForeground(Colors.FONT_GRAY);
        dateTime.setFont(FontUtil.getDefaultFont(14));

        size.setForeground(Colors.FONT_GRAY);
        size.setFont(FontUtil.getDefaultFont(14));
    }

    private void initView() {
        setLayout(new BorderLayout());

        JPanel nameRow = new JPanel(new BorderLayout());
        nameRow.setOpaque(false);
        nameRow.add(name, BorderLayout.CENTER);

        JPanel dateTimeRow = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
        dateTimeRow.setOpaque(false);
        dateTimeRow.add(dateTime);

        // 文字区上下 10、左 10、右 8，与会话列表完全一致
        JPanel centerPanel = new JPanel();
        centerPanel.setOpaque(false);
        centerPanel.setLayout(new BoxLayout(centerPanel, BoxLayout.Y_AXIS));
        centerPanel.setBorder(new EmptyBorder(10, CONTENT_INSET_LEFT, 10, 8));
        centerPanel.add(nameRow);
        centerPanel.add(Box.createVerticalStrut(2));
        centerPanel.add(dateTimeRow);

        JPanel rightPanel = new JPanel(new BorderLayout());
        rightPanel.setOpaque(false);
        rightPanel.setBorder(new EmptyBorder(10, 6, 7, 0));
        rightPanel.add(size, BorderLayout.NORTH);

        add(avatar, BorderLayout.WEST);
        add(centerPanel, BorderLayout.CENTER);
        add(rightPanel, BorderLayout.EAST);
    }
}