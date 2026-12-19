package cn.shu.wechat.swing.components;

import cn.shu.wechat.utils.FontUtil;

import javax.swing.*;
import javax.swing.event.CaretListener;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import java.awt.*;

/**
 * Created by 舒新胜 on 17-5-29.
 */
public class RCPasswordField extends JPasswordField {
    private String placeholder;
    private DocumentListener documentListener;

    public RCPasswordField() {
        setBackground(Colors.CARD_BACKGROUND);
        setForeground(Colors.FONT_BLACK);
        setCaretColor(Color.GRAY);
        setBorder(null);

         documentListener = new DocumentListener() {
            @Override
            public void insertUpdate(DocumentEvent e) {
            }

            @Override
            public void removeUpdate(DocumentEvent e) {
                if (getPassword().length < 1) {
                    repaint();
                }

            }

            @Override
            public void changedUpdate(DocumentEvent e) {

            }
        };
        getDocument().addDocumentListener(documentListener);
    }

    @Override
    protected void paintComponent(Graphics g) {

        super.paintComponent(g);

        Graphics2D g2 = (Graphics2D) g;
        if (getPassword().length < 1) {
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setBackground(Color.gray);
            g2.setFont(FontUtil.getDefaultFont());
            g2.setColor(Color.GRAY);
            g2.drawString(placeholder, 10, 25);
            g2.dispose();
        }

    }
    @Override
    public void removeNotify() {
        // 清理资源
        getDocument().removeDocumentListener(documentListener);
        for (CaretListener caretListener : getCaretListeners()) {
            removeCaretListener(caretListener);
        }
        setCaret(null);
        super.removeNotify();
    }
    public String getPlaceholder() {
        return placeholder;
    }

    public void setPlaceholder(String placeholder) {
        this.placeholder = placeholder;
    }
}
