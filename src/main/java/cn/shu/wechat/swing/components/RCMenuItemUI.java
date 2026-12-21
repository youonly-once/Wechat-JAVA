package cn.shu.wechat.swing.components;

import cn.shu.wechat.utils.FontUtil;

import javax.swing.*;
import javax.swing.plaf.basic.BasicMenuItemUI;
import java.awt.*;

/**
 * Created by 舒新胜 on 2017/6/5.
 */
public class RCMenuItemUI extends BasicMenuItemUI {

    private int width;
    private int height;

    public RCMenuItemUI() {
        this(70, 36);
    }

    public RCMenuItemUI(int width, int height) {

        this.width = width;
        this.height = height;
    }

    @Override
    public void installUI(JComponent c) {
        super.installUI(c);

        c.setPreferredSize(new Dimension(width, height));
        c.setBackground(Colors.CARD_BACKGROUND);
        c.setFont(FontUtil.getDefaultFont(16));
        c.setBorder(null);
        selectionForeground = Colors.FONT_BLACK;
        selectionBackground = Colors.SCROLL_BAR_TRACK_LIGHT;

        // 设置图标后需要按"图标 + 间距 + 文字"重算宽度，否则固定宽度会把文字裁掉
        c.addPropertyChangeListener(AbstractButton.ICON_CHANGED_PROPERTY, e -> fitWidthToContent(c));
        c.addPropertyChangeListener("text", e -> fitWidthToContent(c));
    }

    /**
     * 没有图标时保持原有固定尺寸；有图标时按内容加宽，保证图标与文字都不被裁切。
     */
    private void fitWidthToContent(JComponent c) {
        JMenuItem item = (JMenuItem) c;
        Icon icon = item.getIcon();
        if (icon == null) {
            item.setPreferredSize(new Dimension(width, height));
            return;
        }
        FontMetrics fm = item.getFontMetrics(item.getFont());
        String text = item.getText();
        int textWidth = text == null ? 0 : fm.stringWidth(text);
        Insets insets = item.getInsets();
        int needWidth = insets.left + insets.right + icon.getIconWidth()
                + item.getIconTextGap() + textWidth + 8;
        item.setPreferredSize(new Dimension(Math.max(width, needWidth), height));
        item.revalidate();
    }

    @Override
    protected void paintText(Graphics g, JMenuItem menuItem, Rectangle textRect, String text) {
        if (menuItem.getIcon() != null) {
            // 带图标时沿用默认布局给出的文字矩形，避免文字被居中到图标上方
            super.paintText(g, menuItem, textRect, text);
            return;
        }
        int x = (int) ((menuItem.getSize().getWidth() - textRect.width) / 2);

        g.setColor(Colors.FONT_BLACK);
        Rectangle newRect = new Rectangle(x, textRect.y, textRect.width, textRect.height);
        super.paintText(g, menuItem, newRect, text);
    }
}