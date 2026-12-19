package cn.shu.wechat.swing.panels.chat;

import cn.shu.wechat.swing.components.Colors;
import cn.shu.wechat.swing.components.GBC;
import cn.shu.wechat.swing.components.RCBorder;
import cn.shu.wechat.swing.components.RCPopupMenu;
import cn.shu.wechat.swing.listener.ExpressionListener;
import cn.shu.wechat.utils.IconUtil;

import javax.swing.*;
import java.awt.*;

/**
 * Created by 舒新胜 on 04/07/2017.
 */
public class MessageEditorExpressionPopup extends RCPopupMenu {
    private static final int WIDTH = 600;
    private static final int HEIGHT = 350;

    private JPanel listPanel;
    private JPanel tabIconPanel;

    private JPanel emojiTabPanel;
    private JLabel emojiTabLabel;
    private MessageEditorEmojiPanel messageEditorEmojiPanel;


    private CardLayout cardLayout;
    public static final String EMOJI = "EMOJI";


    public MessageEditorExpressionPopup() {
        initComponents();
        initView();

        selectTab(emojiTabPanel);
    }

    private void initComponents() {
        listPanel = new JPanel();
        listPanel.setBorder(new RCBorder(RCBorder.BOTTOM, Colors.LIGHT_GRAY));
        listPanel.setBackground(Colors.WINDOW_BACKGROUND);
        cardLayout = new CardLayout();
        listPanel.setLayout(cardLayout);

        tabIconPanel = new JPanel();
        tabIconPanel.setBackground(Colors.WINDOW_BACKGROUND);
        tabIconPanel.setLayout(new FlowLayout(FlowLayout.LEFT, 5, 0));

        emojiTabPanel = new JPanel();
        emojiTabPanel.setBackground(Colors.WINDOW_BACKGROUND);
        emojiTabLabel = new JLabel();
        emojiTabLabel.setIcon(IconUtil.getIcon(this, "/image/smile.png", 23, 23));

        //if (messageEditorEmojiPanel == null) {
            messageEditorEmojiPanel = new MessageEditorEmojiPanel();
       // }


        setBackground(Colors.WINDOW_BACKGROUND);
        this.setPopupSize(WIDTH, HEIGHT);
    }

    private void initView() {
        emojiTabPanel.add(emojiTabLabel);

        tabIconPanel.add(emojiTabPanel);

        listPanel.add(messageEditorEmojiPanel);


        setLayout(new GridBagLayout());
        add(listPanel, new GBC(0, 0).setWeight(1, 1000).setFill(GBC.BOTH));
        add(tabIconPanel, new GBC(0, 1).setWeight(1, 1).setFill(GBC.BOTH).setInsets(3, 0, 0, 0));
    }

    public void setExpressionListener(ExpressionListener listener) {
        messageEditorEmojiPanel.setExpressionListener(listener, this);
    }


    private void selectTab(JPanel tab) {
        tab.setBackground(Colors.SCROLL_BAR_TRACK_LIGHT);
    }


    public void showPanel(String who) {
        cardLayout.show(listPanel, who);
    }

    @Override
    public void setVisible(boolean b) {
        if (!b){
            setInvoker(null);
        }
        super.setVisible(b);
    }
}
