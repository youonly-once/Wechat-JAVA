package cn.shu.wechat.swing.adapter.message.image;

import cn.shu.wechat.swing.adapter.message.BaseMessageViewHolder;
import cn.shu.wechat.swing.components.GBC;

import javax.swing.*;
import java.awt.*;

/**
 * Created by 舒新胜 on 17-6-2.
 */
public class MessageLeftImageViewHolder extends BaseMessageViewHolder {

    public JLabel image = new JLabel();

    private final boolean isGroup;

    private final Dimension imgSize;

    public MessageLeftImageViewHolder(boolean isGroup,Dimension imgSize) {
        this.isGroup = isGroup;
        this.imgSize = imgSize;
        initComponents();
        initView();
    }

    private void initComponents() {

        // 设置图标水平居中
        image.setHorizontalAlignment(SwingConstants.CENTER);

        // 设置图标垂直居中
        image.setVerticalAlignment(SwingConstants.CENTER);
        if (imgSize != null) {
            image.setPreferredSize(imgSize);
        }
        image.setCursor(new Cursor(Cursor.HAND_CURSOR));
    }

    private void initView() {

        setLayout(new GridBagLayout());

        add(time, new GBC(0, 0).setWeight(1, 1)
                .setAnchor(GBC.NORTH).setInsets(0, 0, 0, 0).setGridWidth(4)
                .setFill(GBC.HORIZONTAL));


        add(avatar, new GBC(0, 1).setWeight(0, 1)
                .setAnchor(GBC.NORTHWEST).setInsets(0, 5, 0, 0).setFill(GBC.NONE)
                .setGridHeight(2));
        int newLine = 0;
        if (isGroup) {
            //占位，当sender设置top为-10，而time被隐藏则sender被遮住
            add(Box.createVerticalStrut(10), new GBC(1, 0)
                    .setWeight(10, 100).setGridWidth(4)); // 占位行

            add(sender, new GBC(1, 1).setWeight(0, 1)
                    .setAnchor(GBC.NORTHWEST).setInsets(-10, 9, 0, 0).setFill(GBC.NONE));
            newLine = 1;
        }

        add(image, new GBC(1, 1 + newLine).setWeight(0, 10)
                .setAnchor(GBC.WEST).setInsets(0, 12, 0, 0).setFill(GBC.NONE));

        add(revoke, new GBC(2, 1 + newLine).setWeight(1, 1)
                .setAnchor(GBC.WEST).setInsets(0, 5, 0, 0));
        //占位，revoke被隐藏则messageBubble被拉伸到最右边，从而不能左对齐
        add(Box.createHorizontalStrut(5), new GBC(3, 1 + newLine).setWeight(1, 100)); // 占位行

    }
}
