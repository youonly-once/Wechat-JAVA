package cn.shu.wechat.swing.components;

import cn.shu.wechat.utils.EmojiImages;

import javax.swing.*;
import javax.swing.text.AttributeSet;
import javax.swing.text.BadLocationException;
import javax.swing.text.SimpleAttributeSet;
import javax.swing.text.StyleConstants;
import javax.swing.text.StyledDocument;
import java.awt.*;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 字形回退工具。
 * 微软雅黑等物理字体缺少 emoji 与部分符号的字形，整串绘制时会显示成方框（口）；
 * 这里统一提供“按字形覆盖情况分段、逐段换字体”的能力，供 Label 的 UI 与各类文本组件复用，
 * 保证中文仍用微软雅黑，只有缺字形的片段才换成回退字体。
 *
 * @author 舒新胜
 */
public final class FontFallback {

    /**
     * 缺字形时使用的回退字体家族，按顺序取第一个系统里存在的
     */
    private static final String[] FALLBACK_FAMILIES = {"Segoe UI Symbol", "Segoe UI Emoji"};

    /**
     * 回退字体缓存：key 为字号 + 样式
     */
    private static final Map<String, Font> FALLBACK_CACHE = new ConcurrentHashMap<>();

    /**
     * 系统里实际存在的回退字体家族名，懒加载
     */
    private static String fallbackFamily;

    /**
     * 桌面文本渲染提示（ClearType 抗锯齿、分数度量等），懒加载一次
     */
    private static Object desktopTextHints;

    private static boolean desktopTextHintsLoaded;

    private FontFallback() {
    }

    /**
     * 把系统桌面的文本渲染提示应用到绘图上下文。
     * 自己 drawString 时必须显式带上这些提示，否则会退回 Graphics2D 默认设置，
     * 表现为文字发虚、边缘有毛刺（与 Swing 默认标签绘制不一致）
     */
    public static void applyTextHints(Graphics2D g2) {
        if (g2 == null) {
            return;
        }
        if (!desktopTextHintsLoaded) {
            desktopTextHints = Toolkit.getDefaultToolkit().getDesktopProperty("awt.font.desktophints");
            desktopTextHintsLoaded = true;
        }
        if (desktopTextHints instanceof Map<?, ?> hints) {
            for (Map.Entry<?, ?> entry : hints.entrySet()) {
                if (entry.getKey() instanceof RenderingHints.Key key) {
                    g2.setRenderingHint(key, entry.getValue());
                }
            }
        }
    }

    /**
     * 判断文本里是否存在当前字体缺字形的字符（不含即为 false，调用方可直接走默认绘制）
     */
    public static boolean needsFallback(Font base, String text) {
        return base != null && text != null && !text.isEmpty() && base.canDisplayUpTo(text) >= 0;
    }

    /**
     * 取与基础字体同字号、同样式的回退字体
     */
    public static Font fallbackFont(Font base) {
        String key = base.getSize2D() + "@" + base.getStyle();
        return FALLBACK_CACHE.computeIfAbsent(key, k ->
                new Font(fallbackFamily(), base.getStyle(), base.getSize()).deriveFont(base.getSize2D()));
    }

    /**
     * 取可用的回退字体家族名，系统里一个都没有时退回首选项
     */
    public static synchronized String fallbackFamily() {
        if (fallbackFamily == null) {
            String[] available = GraphicsEnvironment.getLocalGraphicsEnvironment().getAvailableFontFamilyNames();
            for (String family : FALLBACK_FAMILIES) {
                for (String name : available) {
                    if (name.equalsIgnoreCase(family)) {
                        fallbackFamily = name;
                        break;
                    }
                }
                if (fallbackFamily != null) {
                    break;
                }
            }
            if (fallbackFamily == null) {
                fallbackFamily = FALLBACK_FAMILIES[0];
            }
        }
        return fallbackFamily;
    }

    /**
     * 按字形覆盖情况分段绘制文本。
     * 全部字符都能显示时直接绘制（绝大多数情况），否则把覆盖情况相同的连续字符归为一段，逐段换字体绘制。
     *
     * @param g     绘图上下文
     * @param text  待绘制文本
     * @param x     起始 x 坐标
     * @param y     基线 y 坐标
     * @param base  基础字体（如微软雅黑）
     * @param color 文字颜色
     */
    public static void paintString(Graphics g, String text, int x, int y, Font base, Color color) {
        if (text == null || text.isEmpty()) {
            return;
        }
        // emoji 不能交给字体绘制（Java2D 只能画单色轮廓），有彩色素材时也必须走下面的分段绘制
        if (!needsFallback(base, text) && !EmojiImages.containsEmoji(text)) {
            g.setColor(color);
            g.drawString(text, x, y);
            return;
        }

        Graphics2D g2 = (Graphics2D) g.create();
        applyTextHints(g2);
        g2.setColor(color);
        int cursorX = x;
        int index = 0;
        FontMetrics baseMetrics = null;
        while (index < text.length()) {
            int codePoint = text.codePointAt(index);
            ImageIcon emoji = emojiIcon(text, index, base);
            if (emoji != null) {
                if (baseMetrics == null) {
                    baseMetrics = g2.getFontMetrics(base);
                }
                drawEmoji(g2, emoji, cursorX, y, baseMetrics);
                cursorX += emoji.getIconWidth();
                index += EmojiImages.clusterLength(text, index);
                continue;
            }
            boolean covered = base.canDisplay(codePoint);
            // 把覆盖情况相同的连续字符归为一段，减少绘制次数
            int runEnd = index + Character.charCount(codePoint);
            while (runEnd < text.length()) {
                int next = text.codePointAt(runEnd);
                if (base.canDisplay(next) != covered) {
                    break;
                }
                runEnd += Character.charCount(next);
            }
            String run = text.substring(index, runEnd);
            Font runFont = covered ? base : fallbackFont(base);
            g2.setFont(runFont);
            g2.drawString(run, cursorX, y);
            cursorX += g2.getFontMetrics(runFont).stringWidth(run);
            index = runEnd;
        }
        g2.dispose();
    }

    /**
     * 该位置若是 emoji，返回它的彩色贴图；不是 emoji 或素材缺失时返回 null
     */
    private static ImageIcon emojiIcon(String text, int index, Font base) {
        if (base == null) {
            return null;
        }
        String cluster = EmojiImages.clusterAt(text, index);
        return cluster == null ? null : EmojiImages.icon(cluster, emojiSize(base));
    }

    /**
     * emoji 贴图尺寸：与字号保持一致，最小 12px
     */
    public static int emojiSize(Font base) {
        return Math.max(12, Math.round(base.getSize2D()));
    }

    /**
     * 把 emoji 贴图按基线对齐，垂直方向在整行文字高度内居中
     *
     * @param g2       绘图上下文
     * @param icon     emoji 贴图
     * @param x        起始 x 坐标
     * @param baseline 基线 y 坐标
     * @param fm       该行文字的字体度量
     */
    public static void drawEmoji(Graphics2D g2, ImageIcon icon, int x, int baseline, FontMetrics fm) {
        int drawY = baseline - fm.getAscent() + (fm.getHeight() - icon.getIconHeight()) / 2;
        g2.drawImage(icon.getImage(), x, drawY, icon.getIconWidth(), icon.getIconHeight(), null);
    }

    /**
     * 按回退规则计算文本的绘制宽度，分段方式与 {@link #paintString} 保持一致。
     * 调用方需保证文本里确实存在缺字形字符（已通过 needsFallback 判断）
     *
     * @param base            基础字体
     * @param text            待测文本
     * @param baseMetrics     基础字体度量
     * @param fallbackMetrics 回退字体度量
     */
    public static int textWidth(Font base, String text, FontMetrics baseMetrics, FontMetrics fallbackMetrics) {
        if (text == null || text.isEmpty()) {
            return 0;
        }
        int width = 0;
        int index = 0;
        while (index < text.length()) {
            int codePoint = text.codePointAt(index);
            ImageIcon emoji = emojiIcon(text, index, base);
            if (emoji != null) {
                width += emoji.getIconWidth();
                index += EmojiImages.clusterLength(text, index);
                continue;
            }
            boolean covered = base.canDisplay(codePoint);
            int runEnd = index + Character.charCount(codePoint);
            while (runEnd < text.length()) {
                int next = text.codePointAt(runEnd);
                if (base.canDisplay(next) != covered) {
                    break;
                }
                runEnd += Character.charCount(next);
            }
            width += (covered ? baseMetrics : fallbackMetrics).stringWidth(text.substring(index, runEnd));
            index = runEnd;
        }
        return width;
    }

    /**
     * 把文档里缺字形的连续片段标记为回退字体，其余字符与已有属性（颜色、图标、下划线等）保持不变。
     * 用于 JTextPane/JEditorPane 这类基于 StyledDocument 的组件。
     *
     * @param doc  目标文档
     * @param base 基础字体（组件当前字体）
     */
    public static void applyToDocument(StyledDocument doc, Font base) throws BadLocationException {
        if (doc == null || base == null) {
            return;
        }
        int length = doc.getLength();
        if (length <= 0) {
            return;
        }
        String text = doc.getText(0, length);
        if (!needsFallback(base, text)) {
            return;
        }
        int index = 0;
        while (index < text.length()) {
            int codePoint = text.codePointAt(index);
            if (isCovered(base, codePoint)) {
                index += Character.charCount(codePoint);
                continue;
            }
            // 收集连续缺字形的片段
            int runEnd = index + Character.charCount(codePoint);
            while (runEnd < text.length()) {
                int next = text.codePointAt(runEnd);
                if (isCovered(base, next)) {
                    break;
                }
                runEnd += Character.charCount(next);
            }
            doc.setCharacterAttributes(index, runEnd - index, fallbackAttributes(null, base), false);
            index = runEnd;
        }
    }

    /**
     * 该码点是否可以用基础字体显示。
     * U+FFFC 是图片/组件的占位符，绘制时不看字形，不能参与字体回退
     */
    static boolean isCovered(Font base, int codePoint) {
        return codePoint == 0xFFFC || base.canDisplay(codePoint);
    }

    /**
     * 回退字体的字符属性：家族、字号、样式都显式给出，避免样式解析时尺寸丢失。
     * origin 为原有属性，合并而非覆盖，保证图标、下划线等属性不丢失
     *
     * @param origin 原有属性，可为 null
     * @param base   基础字体
     */
    static SimpleAttributeSet fallbackAttributes(AttributeSet origin, Font base) {
        SimpleAttributeSet attrs = origin == null
                ? new SimpleAttributeSet() : new SimpleAttributeSet(origin);
        StyleConstants.setFontFamily(attrs, fallbackFamily());
        StyleConstants.setFontSize(attrs, Math.round(base.getSize2D()));
        StyleConstants.setBold(attrs, base.isBold());
        StyleConstants.setItalic(attrs, base.isItalic());
        return attrs;
    }
}