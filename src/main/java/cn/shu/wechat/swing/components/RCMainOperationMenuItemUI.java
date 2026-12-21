package cn.shu.wechat.swing.components;

import cn.shu.wechat.utils.FontUtil;

import javax.swing.*;
import javax.swing.plaf.basic.BasicMenuItemUI;
import java.awt.*;

/**
 * Created by 舒新胜 on 2017/6/5.
 */
public class RCMainOperationMenuItemUI extends BasicMenuItemUI {
    @Override
    public void installUI(JComponent c) {
        super.installUI(c);

        c.setPreferredSize(new Dimension(160, 44));
        c.setBackground(Colors.CARD_BACKGROUND);
        c.setFont(FontUtil.getDefaultFont(16));
        c.setBorder(new RCBorder(RCBorder.BOTTOM, Colors.LIGHT_GRAY));

        JMenuItem item = (JMenuItem) c;
        item.setHorizontalAlignment(SwingConstants.CENTER);
        item.setHorizontalTextPosition(SwingConstants.RIGHT);
        item.setIconTextGap(8);

        selectionForeground = Colors.FONT_BLACK;
        selectionBackground = Colors.SCROLL_BAR_TRACK_LIGHT;
    }


    @Override
    protected void paintMenuItem(Graphics g, JComponent c, Icon checkIcon, Icon arrowIcon,
                                 Color background, Color foreground, int defaultTextIconGap) {
        JMenuItem item = (JMenuItem) c;
        ButtonModel model = item.getModel();
        boolean active = model.isArmed() && model.isEnabled();

        // 背景
        paintBackground(g, item, active ? selectionBackground : item.getBackground());

        // 图标与文字用 Swing 自带的复合标签布局算法定位（按整数像素给出矩形），
        // 不再手算坐标 drawString；文字仍交给父类的 paintText 绘制，
        // 这样会走组件的 FontRenderContext 与文本抗锯齿设置，不会出现半像素错位导致的发虚
        Font font = item.getFont();
        FontMetrics fm = item.getFontMetrics(font);
        Rectangle viewRect = new Rectangle();
        SwingUtilities.calculateInnerArea(item, viewRect);
        Rectangle iconRect = new Rectangle();
        Rectangle textRect = new Rectangle();
        String text = SwingUtilities.layoutCompoundLabel(item, fm, item.getText(), item.getIcon(),
                item.getVerticalAlignment(), item.getHorizontalAlignment(),
                item.getVerticalTextPosition(), item.getHorizontalTextPosition(),
                viewRect, iconRect, textRect, item.getIconTextGap());

        Icon icon = item.getIcon();
        if (icon != null) {
            icon.paintIcon(item, g, iconRect.x, iconRect.y);
        }

        if (text != null && !text.isEmpty()) {
            g.setFont(font);
            g.setColor(Colors.FONT_BLACK);
            // 父类负责实际绘制：按整数坐标 + 组件字体渲染上下文输出文字
            paintText(g, item, textRect, text);
        }
    }

}