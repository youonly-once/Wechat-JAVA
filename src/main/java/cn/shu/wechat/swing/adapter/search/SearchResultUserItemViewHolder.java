package cn.shu.wechat.swing.adapter.search;

import cn.shu.wechat.swing.components.Colors;
import cn.shu.wechat.swing.components.HighLightLabel;
import cn.shu.wechat.utils.FontUtil;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;

/**
 * 搜索结果每一个通讯录、房间项目
 * Created by 舒新胜 on 17-5-30.
 */
public class SearchResultUserItemViewHolder extends SearchResultItemViewHolder {
    public JLabel avatar = new JLabel();
    public HighLightLabel name = new HighLightLabel(null, Colors.MAIN_COLOR);
    public JLabel type = new JLabel();

    public SearchResultUserItemViewHolder() {
        initComponents();
        initView();
    }

    private void initComponents() {
        avatar.setVerticalAlignment(SwingConstants.CENTER);

        // 字号与会话列表对齐：主名称 16
        name.setFont(FontUtil.getDefaultFont(16));
        name.setForeground(Colors.DARK);
        name.setVerticalAlignment(SwingConstants.CENTER);
        name.setMinimumSize(new Dimension(0, 0));

        // type 只用于承载矢量图标（联系人/聊天房），不再显示文字
        type.setText("");
        type.setVerticalAlignment(SwingConstants.CENTER);
    }

    private void initView() {
        setLayout(new BorderLayout());

        // 文字区左留白与会话列表一致，名称与右侧图标之间留 6
        JPanel textPanel = new JPanel(new BorderLayout(6, 0));
        textPanel.setOpaque(false);
        textPanel.setBorder(new EmptyBorder(0, CONTENT_INSET_LEFT, 0, 0));
        textPanel.add(name, BorderLayout.CENTER);
        textPanel.add(type, BorderLayout.EAST);

        add(avatar, BorderLayout.WEST);
        add(textPanel, BorderLayout.CENTER);
    }
}