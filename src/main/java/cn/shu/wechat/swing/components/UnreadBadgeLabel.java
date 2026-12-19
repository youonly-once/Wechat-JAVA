package cn.shu.wechat.swing.components;

import cn.shu.wechat.utils.FontUtil;

import javax.swing.*;
import java.awt.*;

/**
 * 未读消息角标。
 * 使用自绘圆角背景替代固定尺寸的红点图片，两位及以上数字也能自适应宽度。
 *
 * @author 舒新胜
 */
public class UnreadBadgeLabel extends JLabel {

    /**
     * 角标最小高度
     */
    private static final int HEIGHT = 18;

    /**
     * 角标最小宽度（单数字时呈圆形）
     */
    private static final int MIN_WIDTH = 18;

    /**
     * 数字与左右边缘的额外间距
     */
    private static final int PADDING = 5;

    public UnreadBadgeLabel() {
        setOpaque(false);
        setFont(FontUtil.getDefaultFont(11, Font.BOLD));
        setForeground(Color.WHITE);
        setHorizontalAlignment(CENTER);
        setVerticalAlignment(CENTER);
    }

    @Override
    public Dimension getPreferredSize() {
        String text = getText();
        if (text == null || text.isEmpty()) {
            return new Dimension(0, 0);
        }
        FontMetrics fm = getFontMetrics(getFont());
        return new Dimension(Math.max(MIN_WIDTH, fm.stringWidth(text) + PADDING * 2), HEIGHT);
    }

    @Override
    public Dimension getMinimumSize() {
        // 会话行宽紧张时不允许被压缩，否则角标会只剩一条红边
        return getPreferredSize();
    }

    @Override
    protected void paintComponent(Graphics g) {
        String text = getText();
        if (text == null || text.isEmpty()) {
            return;
        }
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

        FontMetrics fm = g2.getFontMetrics(getFont());
        int width = Math.max(MIN_WIDTH, fm.stringWidth(text) + PADDING * 2);
        int x = getWidth() - width;
        int y = (getHeight() - HEIGHT) / 2;

        g2.setColor(Colors.BADGE_BACKGROUND);
        g2.fillRoundRect(x, y, width, HEIGHT, HEIGHT, HEIGHT);

        g2.setFont(getFont());
        g2.setColor(getForeground());
        int textX = x + (width - fm.stringWidth(text)) / 2;
        int textY = y + (HEIGHT + fm.getAscent() - fm.getDescent()) / 2;
        g2.drawString(text, textX, textY);
        g2.dispose();
    }
}