package cn.shu.wechat.swing.components;

import cn.shu.wechat.swing.label.CornerMarkJLabel;

import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;

/**
 * 最左侧导航栏按钮。
 * 选中与悬浮时绘制圆角背景块，替代原来看不出状态的纯图标切换。
 *
 * @author 舒新胜
 */
public class SidebarNavButton extends CornerMarkJLabel {

    /**
     * 按钮尺寸。
     * 需要容纳 30px 图标与绘制在图标右上角的未读角标，留出足够宽度避免角标被裁切。
     */
    public static final int SIZE = 48;

    private static final int ARC = 10;

    /**
     * 是否为当前选中项
     */
    private boolean active;

    /**
     * 鼠标是否悬浮
     */
    private boolean hover;

    public SidebarNavButton() {
        setOpaque(false);
        setHorizontalAlignment(CENTER);
        setVerticalAlignment(CENTER);
        setCursor(new Cursor(Cursor.HAND_CURSOR));
        setPreferredSize(new Dimension(SIZE, SIZE));
        setMinimumSize(new Dimension(SIZE, SIZE));
        addMouseListener(new MouseAdapter() {
            @Override
            public void mouseEntered(MouseEvent e) {
                hover = true;
                repaint();
            }

            @Override
            public void mouseExited(MouseEvent e) {
                hover = false;
                repaint();
            }
        });
    }

    public boolean isActive() {
        return active;
    }

    /**
     * 设置选中状态，选中态优先级高于悬浮态
     */
    public void setActive(boolean active) {
        if (this.active != active) {
            this.active = active;
            repaint();
        }
    }

    @Override
    protected void paintComponent(Graphics g) {
        if (active || hover) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(active ? Colors.SIDE_BAR_ITEM_ACTIVE : Colors.SIDE_BAR_ITEM_HOVER);
            g2.fillRoundRect(0, 0, getWidth() - 1, getHeight() - 1, ARC, ARC);
            g2.dispose();
        }
        super.paintComponent(g);
    }
}