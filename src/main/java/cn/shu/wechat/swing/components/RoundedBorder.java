package cn.shu.wechat.swing.components;

import javax.swing.border.Border;
import java.awt.*;

/**
 * 圆角边框，用于浅色卡片（如消息输入区）的外轮廓。
 *
 * @author 舒新胜
 */
public class RoundedBorder implements Border {

    private final int arc;
    private final Color color;

    public RoundedBorder(int arc, Color color) {
        this.arc = arc;
        this.color = color;
    }

    @Override
    public void paintBorder(Component c, Graphics g, int x, int y, int width, int height) {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        // 1px 描边按像素网格对齐，避免圆角处的细线被抗锯齿摊成两行灰边而发虚
        g2.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_NORMALIZE);
        g2.setColor(color);
        g2.drawRoundRect(x, y, width - 1, height - 1, arc, arc);
        g2.dispose();
    }

    @Override
    public Insets getBorderInsets(Component c) {
        return new Insets(0, 0, 0, 0);
    }

    @Override
    public boolean isBorderOpaque() {
        return false;
    }
}