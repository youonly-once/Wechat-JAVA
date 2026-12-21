package cn.shu.wechat.swing.components;

import cn.shu.wechat.utils.FontUtil;

import javax.swing.*;
import javax.swing.event.CaretListener;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import java.awt.*;
import java.awt.geom.RoundRectangle2D;

/**
 * Created by 舒新胜 on 17-5-29.
 */
public class RCSearchTextField extends JTextField {

    /**
     * 输入框圆角
     */
    private static final int ARC = 16;

    private RoundRectangle2D.Double shape;
    private final DocumentListener documentListener;
    public RCSearchTextField() {
        setBorder(null);
        setOpaque(false);
        setBackground(Colors.CARD_BACKGROUND);
        setForeground(Colors.TEXT_PRIMARY);
        setCaretColor(Color.GRAY);

        setBorder(BorderFactory.createEmptyBorder(10, 12, 10, 12));
        documentListener = new DocumentListener() {
            @Override
            public void insertUpdate(DocumentEvent e) {
            }

            @Override
            public void removeUpdate(DocumentEvent e) {
                if (getText().isEmpty()) {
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
    public void removeNotify() {
        // 清理资源
        getDocument().removeDocumentListener(documentListener);
        for (CaretListener caretListener : getCaretListeners()) {
            removeCaretListener(caretListener);
        }
        setCaret(null);
        super.removeNotify();
    }
    @Override
    public boolean contains(int x, int y) {
        shape = new RoundRectangle2D.Double(0, 0, getWidth(), getHeight(), ARC, ARC);
        return shape.contains(x, y);
    }

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        // 白色圆角底 + 极浅描边，替代原来的灰色描边空心框
        g2.setColor(Colors.CARD_BACKGROUND);
        g2.fillRoundRect(0, 0, getWidth() - 1, getHeight() - 1, ARC, ARC);
        g2.setColor(Colors.LIGHT_GRAY);
        g2.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, ARC, ARC);
        g2.dispose();

        super.paintComponent(g);

        if (getText().isEmpty()) {
            Graphics2D g3 = (Graphics2D) g.create();
            g3.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g3.setFont(FontUtil.getDefaultFont(14));
            g3.setColor(Colors.TEXT_SECONDARY);
            FontMetrics fm = g3.getFontMetrics();
            int y = (getHeight() + fm.getAscent() - fm.getDescent()) / 2;
            g3.drawString("搜索", 12, y);
            g3.dispose();
        }
    }
}