package cn.shu.wechat.utils;

import lombok.extern.log4j.Log4j2;

import javax.imageio.ImageIO;
import javax.swing.*;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.io.InputStream;
import java.net.URL;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Unicode emoji 彩色贴图工具。
 * Java2D 只能栅格化字体的单色轮廓，不支持 COLR/CPAL 彩色图层，所以哪怕用 Segoe UI Emoji
 * 直接 drawString，画出来也永远是黑白轮廓；微信之所以有颜色，是因为它贴的是 PNG 素材。
 * 这里把 emoji 片段映射到 Noto Color Emoji 的 PNG，按字号缩放后缓存，供各文本组件贴图使用。
 *
 * @author 舒新胜
 */
@Log4j2
public final class EmojiImages {

    /**
     * 素材根目录，文件名是各码点的十六进制小写、以 - 连接，如 1f600.png、1f44d-1f3fb.png
     */
    private static final String RESOURCE_DIR = "/emoji/noto/";

    /**
     * 可能带 emoji 的码点区间，只用于快速预判，最终是否贴图取决于素材里有没有对应图片
     */
    private static final int[][] EMOJI_RANGES = {
            {0x00A9, 0x00A9}, {0x00AE, 0x00AE},
            {0x203C, 0x203C}, {0x2049, 0x2049},
            {0x2122, 0x2122}, {0x2139, 0x2139},
            {0x2190, 0x21FF}, {0x2300, 0x23FF}, {0x24C2, 0x24C2},
            {0x25A0, 0x27BF}, {0x2900, 0x297F}, {0x2B00, 0x2BFF},
            {0x3030, 0x3030}, {0x303D, 0x303D}, {0x3297, 0x3297}, {0x3299, 0x3299},
            {0x1F000, 0x1FAFF}, {0x1FC00, 0x1FFFD}
    };

    /** 变体选择符 16，表示前一个字符按 emoji 呈现 */
    private static final int VS16 = 0xFE0F;
    /** 变体选择符 15，表示前一个字符按文本呈现 */
    private static final int VS15 = 0xFE0E;
    /** 零宽连接符，用于组合家庭、职业等序列 */
    private static final int ZWJ = 0x200D;
    /** 键帽组合符 */
    private static final int KEYCAP = 0x20E3;

    /** 原图（64px）缓存，key 为素材文件名 */
    private static final Map<String, BufferedImage> RAW_CACHE = new ConcurrentHashMap<>();

    /** 缩放后的图标缓存，key 为 素材名@尺寸 */
    private static final Map<String, ImageIcon> ICON_CACHE = new ConcurrentHashMap<>();

    /** 素材存在性缓存，避免反复走类路径查找 */
    private static final Map<String, Boolean> EXIST_CACHE = new ConcurrentHashMap<>();

    private EmojiImages() {
    }

    /**
     * emoji 片段的字符数，非 emoji 时返回该码点本身的字符数
     */
    public static int clusterLength(String text, int start) {
        int end = clusterEnd(text, start);
        return end > start ? end - start : Character.charCount(text.codePointAt(start));
    }

    /**
     * 该码点是否可能是 emoji（只做区间预判，不代表一定有素材）
     */
    public static boolean isEmoji(int codePoint) {
        for (int[] range : EMOJI_RANGES) {
            if (codePoint >= range[0] && codePoint <= range[1]) {
                return true;
            }
        }
        return false;
    }

    /**
     * 取从 start 开始的完整 emoji 片段（含变体选择符、肤色、键帽、ZWJ 组合序列）；
     * 不是 emoji 或下标非法时返回 null
     */
    public static String clusterAt(String text, int start) {
        if (text == null || start < 0 || start >= text.length()) {
            return null;
        }
        int end = clusterEnd(text, start);
        return end > start ? text.substring(start, end) : null;
    }

    /**
     * emoji 片段的结束下标，非 emoji 返回 -1
     */
    public static int clusterEnd(String text, int start) {
        int codePoint = text.codePointAt(start);
        int end = start + Character.charCount(codePoint);

        // 键帽序列：#、* 或数字 + 变体选择符 + U+20E3
        if (isKeycapBase(codePoint)) {
            int cursor = end;
            if (cursor < text.length() && text.codePointAt(cursor) == VS16) {
                cursor += 1;
            }
            if (cursor < text.length() && text.codePointAt(cursor) == KEYCAP) {
                return cursor + 1;
            }
            return -1;
        }
        // 快速排除：常规汉字、字母、标点等绝大多数字符直接返回，避免每个字符都遍历区间表
        if (codePoint < 0x00A9 || codePoint > 0x1FFFD || (codePoint > 0x2BFF && codePoint < 0x1F000)) {
            return -1;
        }
        if (!isEmoji(codePoint)) {
            return -1;
        }
        // 国旗：两个区域指示符成对
        if (isRegionalIndicator(codePoint)) {
            if (end < text.length()) {
                int next = text.codePointAt(end);
                if (isRegionalIndicator(next)) {
                    return end + Character.charCount(next);
                }
            }
            return end;
        }
        end = consumeModifiers(text, end);
        // ZWJ 组合序列：👨‍👩‍👦 这类由多个 emoji 用零宽连接符串起来
        while (end < text.length() && text.codePointAt(end) == ZWJ) {
            int nextStart = end + 1;
            if (nextStart >= text.length()) {
                break;
            }
            int next = text.codePointAt(nextStart);
            if (!isEmoji(next)) {
                break;
            }
            end = consumeModifiers(text, nextStart + Character.charCount(next));
        }
        return end;
    }

    /**
     * 取指定尺寸的 emoji 图标，素材缺失时返回 null
     */
    public static ImageIcon icon(String cluster, int size) {
        if (cluster == null || cluster.isEmpty() || size <= 0) {
            return null;
        }
        String key = cluster + "@" + size;
        ImageIcon cached = ICON_CACHE.get(key);
        if (cached != null) {
            return cached;
        }
        BufferedImage raw = loadRaw(cluster);
        if (raw == null) {
            return null;
        }
        ImageIcon icon = new ImageIcon(scale(raw, size));
        ImageIcon exist = ICON_CACHE.putIfAbsent(key, icon);
        return exist != null ? exist : icon;
    }

    /**
     * 文本里是否含有素材齐全的 emoji
     */
    public static boolean containsEmoji(String text) {
        if (text == null || text.isEmpty()) {
            return false;
        }
        int index = 0;
        while (index < text.length()) {
            int codePoint = text.codePointAt(index);
            String cluster = clusterAt(text, index);
            if (cluster != null && hasImage(cluster)) {
                return true;
            }
            index += Character.charCount(codePoint);
        }
        return false;
    }

    /**
     * 是否有该 emoji 的素材
     */
    public static boolean hasImage(String cluster) {
        for (String name : candidateNames(cluster)) {
            if (exists(name)) {
                return true;
            }
        }
        return false;
    }

    /**
     * 消耗 emoji 后面的修饰码点：变体选择符、肤色、键帽符、标签字符
     */
    private static int consumeModifiers(String text, int start) {
        int end = start;
        while (end < text.length()) {
            int next = text.codePointAt(end);
            boolean modifier = next == VS16 || next == VS15 || next == KEYCAP
                    || isSkinTone(next) || (next >= 0xE0020 && next <= 0xE007F);
            if (!modifier) {
                break;
            }
            end += Character.charCount(next);
        }
        return end;
    }

    private static boolean isKeycapBase(int codePoint) {
        return codePoint == '#' || codePoint == '*' || (codePoint >= '0' && codePoint <= '9');
    }

    private static boolean isRegionalIndicator(int codePoint) {
        return codePoint >= 0x1F1E6 && codePoint <= 0x1F1FF;
    }

    private static boolean isSkinTone(int codePoint) {
        return codePoint >= 0x1F3FB && codePoint <= 0x1F3FF;
    }

    /**
     * 读取原始素材，多个候选名依次尝试（带/不带变体选择符、只取首码点）
     */
    private static BufferedImage loadRaw(String cluster) {
        for (String name : candidateNames(cluster)) {
            if (!exists(name)) {
                continue;
            }
            BufferedImage cached = RAW_CACHE.get(name);
            if (cached != null) {
                return cached;
            }
            URL url = EmojiImages.class.getResource(RESOURCE_DIR + name + ".png");
            if (url == null) {
                EXIST_CACHE.put(name, Boolean.FALSE);
                continue;
            }
            try (InputStream in = url.openStream()) {
                BufferedImage image = ImageIO.read(in);
                if (image != null) {
                    RAW_CACHE.putIfAbsent(name, image);
                    return image;
                }
            } catch (IOException e) {
                log.warn("emoji 素材读取失败: {}", name, e);
            }
            EXIST_CACHE.put(name, Boolean.FALSE);
        }
        return null;
    }

    /**
     * 类路径里是否存在该素材
     */
    private static boolean exists(String name) {
        Boolean cached = EXIST_CACHE.get(name);
        if (cached != null) {
            return cached;
        }
        URL url = EmojiImages.class.getResource(RESOURCE_DIR + name + ".png");
        boolean exist = url != null;
        EXIST_CACHE.put(name, exist);
        return exist;
    }

    /**
     * 把 64px 素材缩放到目标尺寸，双线性插值后落到 ARGB 图上，避免每次绘制都做缩放
     */
    private static BufferedImage scale(BufferedImage raw, int size) {
        if (raw.getWidth() == size && raw.getHeight() == size) {
            return raw;
        }
        BufferedImage scaled = new BufferedImage(size, size, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g2 = scaled.createGraphics();
        g2.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
        g2.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.drawImage(raw, 0, 0, size, size, null);
        g2.dispose();
        return scaled;
    }

    /**
     * 素材候选文件名：未去变体选择符的原始序列、去掉变体选择符的序列、首码点、首码点加 VS16
     */
    private static List<String> candidateNames(String cluster) {
        List<String> names = new ArrayList<>(4);
        if (cluster == null || cluster.isEmpty()) {
            return names;
        }
        names.add(toName(cluster));
        String withoutVs = stripVariationSelectors(cluster);
        if (!withoutVs.equals(cluster) && !withoutVs.isEmpty()) {
            addIfAbsent(names, toName(withoutVs));
        }
        int firstCodePoint = cluster.codePointAt(0);
        String base = toName(new String(Character.toChars(firstCodePoint)));
        addIfAbsent(names, base);
        addIfAbsent(names, base + "-fe0f");
        return names;
    }

    private static void addIfAbsent(List<String> names, String name) {
        if (!names.contains(name)) {
            names.add(name);
        }
    }

    private static String stripVariationSelectors(String cluster) {
        StringBuilder sb = new StringBuilder(cluster.length());
        cluster.codePoints()
                .filter(codePoint -> codePoint != VS16 && codePoint != VS15)
                .forEach(sb::appendCodePoint);
        return sb.toString();
    }

    /**
     * 码点序列转素材文件名：每个码点至少 4 位十六进制小写
     */
    private static String toName(String cluster) {
        StringBuilder sb = new StringBuilder(cluster.length() * 2);
        cluster.codePoints().forEach(codePoint -> {
            if (sb.length() > 0) {
                sb.append('-');
            }
            String hex = Integer.toHexString(codePoint);
            for (int i = hex.length(); i < 4; i++) {
                sb.append('0');
            }
            sb.append(hex);
        });
        return sb.toString();
    }
}