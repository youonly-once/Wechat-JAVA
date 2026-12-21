package cn.shu.wechat.utils;

import java.awt.*;
import java.awt.geom.AffineTransform;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Created by 舒新胜 on 17-5-29.
 */
public class FontUtil {
    private static final Font font;
    private static final Font iconFont;
    /**
     * 派生字体缓存：key 由 设备字号 + 样式 + 缩放 组成，避免列表滚动等高频场景重复 deriveFont
     */
    private static final Map<Long, Font> FONT_CACHE = new ConcurrentHashMap<>();

    static {
        if (OSUtil.getOsType() == OSUtil.Windows) {
            //SansSerif
            iconFont = new Font("微软雅黑", Font.PLAIN, 16);
            font=iconFont;
            //font = new Font("微软雅黑", Font.PLAIN, 14);
        } else {
            font = new Font("PingFang SC", Font.PLAIN, 16);
            iconFont = font;
        }
    }

    public static Font getDefaultFont() {
        return getDefaultFont(16, Font.PLAIN);
    }

    public static Font getDefaultFont(int size) {
        return getDefaultFont(size, Font.PLAIN);
    }

    public static Font getDefaultFont(int size, int style) {
        return deriveFont(font, size, style);
    }

    public static Font getDefaultIconFont() {
        return getDefaultIconFont(16, Font.PLAIN);
    }

    public static Font getDefaultIconFont(int size, int style) {
        return deriveFont(iconFont, size, style);
    }

    /**
     * 当前屏幕缩放比：100% 为 1.0，125% 为 1.25，150% 为 1.5。
     * 供字体、图标按设备像素取整使用，取不到时按 1.0 处理。
     */
    public static double getScale() {
        try {
            AffineTransform tx = GraphicsEnvironment.getLocalGraphicsEnvironment()
                    .getDefaultScreenDevice().getDefaultConfiguration().getDefaultTransform();
            double scale = tx.getScaleX();
            return scale > 0 ? scale : 1.0;
        } catch (Throwable t) {
            return 1.0;
        }
    }

    /**
     * 按设备像素取整后再换算回逻辑字号。
     * 系统缩放为分数（如 125%）时，15px 会被栅格化成 18.75 个设备像素，笔画只能落在半像素上，
     * 表现为"细、发虚"；这里改成按 19 个设备像素栅格化（对应逻辑 15.2px），笔画即可对齐像素网格。
     */
    private static Font deriveFont(Font base, int size, int style) {
        double scale = getScale();
        int deviceSize = Math.max(1, (int) Math.round(size * scale));
        long key = ((long) deviceSize << 24) | ((long) style << 12) | Math.round(scale * 100);
        return FONT_CACHE.computeIfAbsent(key, k -> base.deriveFont(style, (float) (deviceSize / scale)));
    }

}