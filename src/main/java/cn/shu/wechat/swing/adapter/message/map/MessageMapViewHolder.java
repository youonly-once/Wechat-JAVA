package cn.shu.wechat.swing.adapter.message.map;

import cn.shu.wechat.swing.adapter.message.BaseMessageViewHolder;
import cn.shu.wechat.swing.components.GBC;
import cn.shu.wechat.swing.components.message.RCAttachmentMessageBubble;
import cn.shu.wechat.swing.components.message.TagPanel;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.awt.event.MouseAdapter;

/**
 * App 消息
 * @author 舒新胜
 * @date 2021-8-2
 */

public abstract class MessageMapViewHolder extends BaseMessageViewHolder {
    public final static int maxWidth = 250;
    public final static int maxHeight = 150;

    /**
     * APP消息标题
     */
    public final JTextArea title = new JTextArea();

    /**
     * APP消息标题
     */
    public final JTextArea desc = new JTextArea();


    public RCAttachmentMessageBubble messageBubble;

    /**
     * APP图标
     */
    public final JLabel imageLabel = new JLabel();

    protected Dimension imgSize;
    public MessageMapViewHolder(Dimension imgSize) {
        this.imgSize = imgSize;
        initComponents();
        initView();
        setListeners();
    }

    protected void initComponents() {
        initBubble();
    }
    protected void setListeners() {
        MouseAdapter listener = messageBubble.getMouseListener();
        title.addMouseListener(listener);
        desc.addMouseListener(listener);
        imageLabel.addMouseListener(listener);

    }

    protected void initBubble(){

    }
    protected void initView() {
        imageLabel.setPreferredSize(imgSize);

        title.setFont(new Font("楷体",Font.BOLD,18));
        title.setEditable(false);
        title.setOpaque(false);
        title.setLineWrap(true);
        title.setWrapStyleWord(true);
        title.setCursor(new Cursor(Cursor.HAND_CURSOR));



        desc.setFont(new Font("楷体",Font.PLAIN,14));
        desc.setForeground(Color.GRAY);
        desc.setEditable(false);
        desc.setOpaque(false);
        desc.setLineWrap(true);
        desc.setWrapStyleWord(true);
        desc.setCursor(new Cursor(Cursor.HAND_CURSOR));

        imageLabel.setHorizontalAlignment(JLabel.CENTER);


        messageBubble.setCursor(new Cursor(Cursor.HAND_CURSOR));
        messageBubble.setLayout(new GridBagLayout());
        messageBubble.add(title,        new GBC(0, 0).setGridWidth(1).setAnchor(GBC.WEST).setFill(GBC.BOTH).setFill(GBC.HORIZONTAL).setInsets(5, 5, 0, 5));
        messageBubble.add(desc,        new GBC(0, 1).setGridWidth(1).setAnchor(GBC.WEST).setFill(GBC.BOTH).setFill(GBC.HORIZONTAL).setInsets(5, 5, 0, 5));

    }
}
