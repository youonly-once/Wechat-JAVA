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

        c.setPreferredSize(new Dimension(150, 40));
        c.setBackground(Colors.CARD_BACKGROUND);
        c.setFont(FontUtil.getDefaultFont(13));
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

        Icon icon = item.getIcon();
        int iconWidth = icon == null ? 0 : icon.getIconWidth();
        int iconHeight = icon == null ? 0 : icon.getIconHeight();
        int gap = icon == null ? 0 : item.getIconTextGap();
        Font font = item.getFont();
        FontMetrics fm = g.getFontMetrics(font);
        String text = item.getText();
        int textWidth = text == null ? 0 : fm.stringWidth(text);

        // 图标与文字作为整体水平居中
        int totalWidth = iconWidth + gap + textWidth;
        int startX = Math.max(0, (item.getWidth() - totalWidth) / 2);
        int centerY = item.getHeight() / 2;

        if (icon != null) {
            icon.paintIcon(item, g, startX, centerY - iconHeight / 2);
        }

        if (text != null && !text.isEmpty()) {
            g.setFont(font);
            g.setColor(Colors.FONT_BLACK);
            int textX = startX + iconWidth + gap;
            int textY = centerY + (fm.getAscent() - fm.getDescent()) / 2;
            g.drawString(text, textX, textY);
        }
    }

}
