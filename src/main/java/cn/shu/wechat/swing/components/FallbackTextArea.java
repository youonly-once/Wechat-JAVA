package cn.shu.wechat.swing.components;

import cn.shu.wechat.utils.EmojiImages;

import javax.swing.*;
import javax.swing.text.BadLocationException;
import javax.swing.text.Caret;
import javax.swing.text.Highlighter;
import java.awt.*;
import java.awt.geom.Rectangle2D;

/**
 * 支持字形回退的文本域。
 * JTextArea 只用组件字体绘制，微软雅黑缺字形的 emoji 会显示成方框（口）；
 * 这里在文本含缺字形字符时接管绘制：行内布局仍由父类视图算好，坐标通过 modelToView2D 取得，
 * 字符按“雅黑能显示的用雅黑、缺字形的用回退字体”分段绘制，因此换行与原来完全一致。
 * 不含缺字形字符时直接走父类绘制，没有任何额外开销。
 *
 * @author 舒新胜
 */
public class FallbackTextArea extends JTextArea {

    @Override
    protected void paintComponent(Graphics g) {
        Font base = getFont();
        String text = getText();
        if (g == null || base == null || text == null || text.isEmpty()
                || (!FontFallback.needsFallback(base, text) && !EmojiImages.containsEmoji(text))) {
            super.paintComponent(g);
            return;
        }

        Graphics2D g2 = (Graphics2D) g.create();
        // 与 Swing 默认文本绘制保持一致的抗锯齿设置，避免字形发虚、出现毛刺
        FontFallback.applyTextHints(g2);
        // 背景：非 opaque 时由父容器负责
        if (isOpaque()) {
            g2.setColor(getBackground());
            g2.fillRect(0, 0, getWidth(), getHeight());
        }
        // 选区
        Highlighter highlighter = getHighlighter();
        if (highlighter != null) {
            highlighter.paint(g2);
        }
        // 文本
        paintText(g2, base, text);
        // 插入符
        Caret caret = getCaret();
        if (caret != null && caret.isVisible()) {
            caret.paint(g2);
        }
        g2.dispose();
    }

    /**
     * 该位置若是 emoji，返回它的彩色贴图；不是 emoji 或素材缺失时返回 null
     */
    private ImageIcon emojiIcon(String text, int index, Font base) {
        String cluster = EmojiImages.clusterAt(text, index);
        return cluster == null ? null : EmojiImages.icon(cluster, FontFallback.emojiSize(base));
    }

    /**
     * 按行内坐标绘制 emoji 贴图
     */
    private void paintEmoji(Graphics2D g, Font base, int offset, ImageIcon emoji) {
        Rectangle2D rect = viewRect(offset);
        if (rect == null) {
            return;
        }
        FontMetrics metrics = getFontMetrics(base);
        FontFallback.drawEmoji(g, emoji, (int) Math.round(rect.getX()),
                (int) Math.round(rect.getY() + metrics.getAscent()), metrics);
    }

    /**
     * 按字形覆盖情况分段绘制整段文本
     */
    private void paintText(Graphics2D g, Font base, String text) {
        int index = 0;
        while (index < text.length()) {
            int codePoint = text.codePointAt(index);
            if (codePoint == '\n') {
                // 换行本身没有字形
                index++;
                continue;
            }
            // emoji 走彩色贴图，不能交给字体绘制（Java2D 只能画单色轮廓）
            ImageIcon emoji = emojiIcon(text, index, base);
            if (emoji != null) {
                paintEmoji(g, base, index, emoji);
                index += EmojiImages.clusterLength(text, index);
                continue;
            }
            boolean covered = base.canDisplay(codePoint);
            int runEnd = index + Character.charCount(codePoint);
            while (runEnd < text.length()) {
                int next = text.codePointAt(runEnd);
                if (next == '\n' || base.canDisplay(next) != covered) {
                    break;
                }
                runEnd += Character.charCount(next);
            }
            paintRun(g, base, text, index, runEnd, covered);
            index = runEnd;
        }
    }

    /**
     * 绘制一个片段。片段可能跨行（自动换行时），跨行则对半拆开递归处理。
     */
    private void paintRun(Graphics2D g, Font base, String text, int start, int end, boolean covered) {
        Rectangle2D rect = viewRect(start);
        if (rect == null || end <= start) {
            return;
        }
        if (end - start > 1) {
            Rectangle2D endRect = viewRect(end);
            if (endRect != null && Math.abs(endRect.getY() - rect.getY()) > 0.5) {
                int mid = start + (end - start) / 2;
                // 不要把代理对拆成两半
                if (mid > start && Character.isLowSurrogate(text.charAt(mid))) {
                    mid--;
                }
                if (mid <= start) {
                    mid = start + 1;
                }
                paintRun(g, base, text, start, mid, covered);
                paintRun(g, base, text, mid, end, covered);
                return;
            }
        }

        Font runFont = covered ? base : FontFallback.fallbackFont(base);
        FontMetrics metrics = getFontMetrics(runFont);
        g.setFont(runFont);
        g.setColor(getForeground());
        g.drawString(text.substring(start, end), (int) Math.round(rect.getX()),
                (int) Math.round(rect.getY() + metrics.getAscent()));
    }

    /**
     * modelToView2D 的容错包装：偏移越界时返回 null，避免绘制时抛异常
     */
    private Rectangle2D viewRect(int offset) {
        try {
            return modelToView2D(offset);
        } catch (BadLocationException e) {
            return null;
        }
    }
}