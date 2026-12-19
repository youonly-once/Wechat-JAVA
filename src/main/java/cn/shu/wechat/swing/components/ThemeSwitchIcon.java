package cn.shu.wechat.swing.components;

import javax.swing.*;
import java.awt.*;
import java.awt.geom.Area;
import java.awt.geom.Ellipse2D;

/**
 * 主题切换图标：太阳表示浅色主题，月亮表示深色主题。
 * 颜色取自主题色，两套主题下都清晰可见。
 *
 * @author 舒新胜
 */
public class ThemeSwitchIcon implements Icon {

    private static final int SIZE = 18;
    private final Type type;

    public ThemeSwitchIcon(Type type) {
        this.type = type;
    }

    @Override
    public void paintIcon(Component c, Graphics g, int x, int y) {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);
        g2.translate(x, y);
        g2.setColor(Colors.DARKER);
        if (type == Type.LIGHT) {
            paintSun(g2);
        } else {
            paintMoon(g2);
        }
        g2.dispose();
    }

    /**
     * 太阳：实心圆 + 八条光芒
     */
    private void paintSun(Graphics2D g2) {
        int center = SIZE / 2;
        int radius = 4;
        g2.fillOval(center - radius, center - radius, radius * 2, radius * 2);
        g2.setStroke(new BasicStroke(1.6f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        for (int i = 0; i < 8; i++) {
            double angle = Math.PI / 4 * i;
            int inner = 6;
            int outer = 8;
            int x1 = center + (int) Math.round(Math.cos(angle) * inner);
            int y1 = center + (int) Math.round(Math.sin(angle) * inner);
            int x2 = center + (int) Math.round(Math.cos(angle) * outer);
            int y2 = center + (int) Math.round(Math.sin(angle) * outer);
            g2.drawLine(x1, y1, x2, y2);
        }
    }

    /**
     * 月亮：两个圆相减得到月牙
     */
    private void paintMoon(Graphics2D g2) {
        Area moon = new Area(new Ellipse2D.Float(2f, 2f, 13f, 13f));
        moon.subtract(new Area(new Ellipse2D.Float(6.5f, 0.5f, 13f, 13f)));
        moon.transform(java.awt.geom.AffineTransform.getRotateInstance(Math.toRadians(-18), 9, 9));
        g2.fill(moon);
    }

    @Override
    public int getIconWidth() {
        return SIZE;
    }

    @Override
    public int getIconHeight() {
        return SIZE;
    }

    public enum Type {
        /**
         * 浅色主题（太阳）
         */
        LIGHT,
        /**
         * 深色主题（月亮）
         */
        DARK
    }
}