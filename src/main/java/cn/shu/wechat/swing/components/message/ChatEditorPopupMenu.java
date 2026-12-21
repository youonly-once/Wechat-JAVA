package cn.shu.wechat.swing.components.message;

import cn.shu.wechat.swing.components.*;
import cn.shu.wechat.utils.ClipboardUtil;

import javax.swing.*;
import javax.swing.border.LineBorder;
import java.awt.*;
import java.awt.event.ActionEvent;

/**
 * Created by 舒新胜 on 2017/6/5.
 */
public class ChatEditorPopupMenu extends RCPopupMenu {
    JMenuItem selectAllItem = new JMenuItem("全选");
    JMenuItem copyItem = new JMenuItem("复制");
    JMenuItem cutItem = new JMenuItem("剪切");
    JMenuItem pasteItem = new JMenuItem("粘贴");
    JMenuItem deleteItem = new JMenuItem("删除");

    public ChatEditorPopupMenu() {
        initMenuItem();
    }

    private void initMenuItem() {
        Cursor handCursor = new Cursor(Cursor.HAND_CURSOR);
        selectAllItem.setCursor(handCursor);
        selectAllItem.setUI(new RCMainOperationMenuItemUI());
        selectAllItem.setIcon(LineIcons.selectAll());
        selectAllItem.setIconTextGap(8);
        selectAllItem.addActionListener(new AbstractAction() {
            @Override
            public void actionPerformed(ActionEvent e) {
                JTextPane textPane = (JTextPane) getInvoker();
                textPane.selectAll();
            }
        });


        copyItem.setUI(new RCMainOperationMenuItemUI());
        copyItem.setIcon(LineIcons.copy());
        copyItem.setIconTextGap(8);
        copyItem.setCursor(handCursor);
        copyItem.addActionListener(new AbstractAction() {
            @Override
            public void actionPerformed(ActionEvent e) {
                JTextPane textPane = (JTextPane) getInvoker();

                String text = textPane.getSelectedText();
                if (text != null) {
                    ClipboardUtil.copyString(text);
                }
            }
        });


        cutItem.setCursor(handCursor);
        cutItem.setUI(new RCMainOperationMenuItemUI());
        cutItem.setIcon(LineIcons.scissors());
        cutItem.setIconTextGap(8);
        cutItem.addActionListener(new AbstractAction() {
            @Override
            public void actionPerformed(ActionEvent e) {
                JTextPane textPane = (JTextPane) getInvoker();
                String text = textPane.getSelectedText();
                if (text != null) {
                    ClipboardUtil.copyString(text);
                    textPane.replaceSelection("");
                }
            }
        });
        pasteItem.setCursor(handCursor);
        pasteItem.setUI(new RCMainOperationMenuItemUI());
        pasteItem.setIcon(LineIcons.paste());
        pasteItem.setIconTextGap(8);
        pasteItem.addActionListener(new AbstractAction() {
            @Override
            public void actionPerformed(ActionEvent e) {
                RCTextEditor textEditor = (RCTextEditor) getInvoker();
                textEditor.paste();
                //ChatPanel.getContext().paste();
            }
        });

        deleteItem.setCursor(handCursor);
        deleteItem.setUI(new RCMainOperationMenuItemUI());
        deleteItem.setIcon(LineIcons.delete());
        deleteItem.setIconTextGap(8);
        deleteItem.addActionListener(new AbstractAction() {
            @Override
            public void actionPerformed(ActionEvent e) {
                JTextPane textPane = (JTextPane) getInvoker();
                String text = textPane.getSelectedText();
                if (text != null) {
                    textPane.replaceSelection("");
                }


                //textPane.insertComponent(new FileEditorThumbnail("/Users/舒新胜/使用说明.doc"));

            }
        });

        this.add(selectAllItem);
        this.add(copyItem);
        this.add(cutItem);
        this.add(pasteItem);
        this.add(deleteItem);

        setBorder(new LineBorder(Colors.SCROLL_BAR_TRACK_LIGHT));
        setBackground(Colors.CARD_BACKGROUND);
    }

    @Override
    public void show(Component invoker, int x, int y) {
        RCTextEditor editor = (RCTextEditor) invoker;
        if (editor.getSelectedText() == null) {
            copyItem.setEnabled(false);
            cutItem.setEnabled(false);
            deleteItem.setEnabled(false);
        } else {
            copyItem.setEnabled(true);
            cutItem.setEnabled(true);
            deleteItem.setEnabled(true);
        }
        super.show(invoker, x, y);
    }
}
