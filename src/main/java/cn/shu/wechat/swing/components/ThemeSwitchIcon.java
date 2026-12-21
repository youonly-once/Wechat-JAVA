package cn.shu.wechat.swing.components;

import javax.swing.*;
import java.awt.*;
import java.awt.geom.AffineTransform;
import java.awt.geom.Area;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Line2D;
import java.awt.geom.Rectangle2D;

/**
 * 主题切换图标：太阳表示浅色主题，月亮表示深色主题。
 * 颜色取自主题色，两套主题下都清晰可见。
 *
 * @author 舒新胜
 */
public class ThemeSwitchIcon implements Icon {

    /**
     * 图标尺寸，与左侧竖边栏其他导航图标保持一致
     */
    private static final int SIZE = 30;
    /**
     * 造型基准画布，图形坐标都按 20×20 设计后等比缩放到 SIZE
     */
    private static final float BASE = 20f;
    /**
     * 线宽（20×20 画布），换算后屏幕上恒定为 1.6px，与竖边栏图标一致
     */
    private static final float STROKE = 1.6f;

    private final Type type;
    /**
     * 是否为当前选中主题：选中用主色，未选中用次要文字色，与竖边栏其他图标一致
     */
    private final boolean active;

    public ThemeSwitchIcon(Type type) {
        this(type, false);
    }

    public ThemeSwitchIcon(Type type, boolean active) {
        this.type = type;
        this.active = active;
    }

    @Override
    public void paintIcon(Component c, Graphics g, int x, int y) {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_NORMALIZE);
        g2.translate(x, y);
        g2.scale(SIZE / BASE, SIZE / BASE);
        g2.setStroke(new BasicStroke(STROKE * BASE / SIZE, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g2.setColor(active ? Colors.MAIN_COLOR : Colors.TEXT_SECONDARY);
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
        float center = BASE / 2;
        float radius = 3.6f;
        g2.fill(new Ellipse2D.Float(center - radius, center - radius, radius * 2, radius * 2));
        for (int i = 0; i < 8; i++) {
            double angle = Math.PI / 4 * i;
            float inner = 5.6f;
            float outer = 8.6f;
            float x1 = center + (float) (Math.cos(angle) * inner);
            float y1 = center + (float) (Math.sin(angle) * inner);
            float x2 = center + (float) (Math.cos(angle) * outer);
            float y2 = center + (float) (Math.sin(angle) * outer);
            g2.draw(new Line2D.Float(x1, y1, x2, y2));
        }
    }

    /**
     * 月亮：两个圆相减得到月牙，按外接框居中后描边绘制
     */
    private void paintMoon(Graphics2D g2) {
        Area moon = new Area(new Ellipse2D.Float(3f, 3f, 14f, 14f));
        moon.subtract(new Area(new Ellipse2D.Float(7.4f, 1.2f, 14f, 14f)));
        moon.transform(AffineTransform.getRotateInstance(Math.toRadians(-18), 10, 10));
        Rectangle2D bounds = moon.getBounds2D();
        moon.transform(AffineTransform.getTranslateInstance(
                (BASE - bounds.getWidth()) / 2 - bounds.getX(),
                (BASE - bounds.getHeight()) / 2 - bounds.getY()));
        g2.draw(moon);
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