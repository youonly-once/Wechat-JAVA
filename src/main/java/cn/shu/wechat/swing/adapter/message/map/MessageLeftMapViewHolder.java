package cn.shu.wechat.swing.adapter.message.map;

import cn.shu.wechat.swing.components.GBC;
import cn.shu.wechat.swing.components.message.RCLeftAttachmentMessageBubble;

import javax.swing.*;
import java.awt.*;

/**
 * @作者 舒新胜
 * @项目 AutoWechat
 * @创建时间 8/15/2021 11:58
 */
public class MessageLeftMapViewHolder extends MessageMapViewHolder {
    private final boolean isGroup;
    public MessageLeftMapViewHolder(boolean isGroup) {
        super(new Dimension(maxWidth,maxHeight));
        this.isGroup = isGroup;

    }

    @Override
    protected void initComponents() {
        super.initComponents();
    }

    @Override
    protected void initBubble() {
        super.initBubble();
        messageBubble = new RCLeftAttachmentMessageBubble(new Insets(0,0,0,0));
    }

    protected void initView() {
        super.initView();
        messageBubble.add(imageLabel,new GBC(0, 2).setGridWidth(1).setAnchor(GBC.CENTER).setFill(GBC.BOTH).setFill(GBC.HORIZONTAL).setInsets(0, 8, 0, 1));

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

        add(messageBubble, new GBC(1, 1 + newLine).setWeight(0, 10)
                .setAnchor(GBC.CENTER).setInsets(0, 5, 0, 0).setFill(GBC.NONE));

        add(revoke, new GBC(2, 1 + newLine).setWeight(1, 1)
                .setAnchor(GBC.WEST).setInsets(0, 5, 0, 0));
        //占位，revoke被隐藏则messageBubble被拉伸到最右边，从而不能左对齐
        add(Box.createHorizontalStrut(5), new GBC(3, 1 + newLine).setWeight(1, 100)); // 占位行
    }

}
