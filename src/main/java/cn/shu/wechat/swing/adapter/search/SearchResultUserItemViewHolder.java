package cn.shu.wechat.swing.adapter.search;

import cn.shu.wechat.swing.components.Colors;
import cn.shu.wechat.swing.components.HighLightLabel;
import cn.shu.wechat.swing.components.RCBorder;
import cn.shu.wechat.utils.FontUtil;

import javax.swing.*;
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
        setPreferredSize(new Dimension(100, HEIGHT));
        setBackground(Colors.WINDOW_BACKGROUND);
        setBorder(new javax.swing.border.EmptyBorder(0, 8, 0, 8));
        setOpaque(true);
        setForeground(Colors.DARK);


        // 字号与会话列表对齐：主名称 16
        name.setFont(FontUtil.getDefaultFont(16));
        name.setForeground(Colors.DARK);
        name.setVerticalAlignment(SwingConstants.CENTER);

        // type 只用于承载矢量图标（联系人/聊天房），不再显示文字
        type.setText("");
        type.setVerticalAlignment(SwingConstants.CENTER);

    }

    private void initView() {
        setLayout(new BorderLayout(5, 0));
        this.add(avatar, BorderLayout.WEST);
        this.add(name, BorderLayout.CENTER);
        this.add(type, BorderLayout.EAST);
    }
}
