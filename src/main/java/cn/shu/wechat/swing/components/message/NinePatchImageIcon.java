package cn.shu.wechat.swing.components.message;


import cn.shu.wechat.swing.theme.ThemeManager;
import com.android.ninepatch.NinePatch;

import javax.imageio.ImageIO;
import javax.swing.*;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.net.URL;

/**
 * 九宫格气泡背景。
 * 深色主题下浅色气泡在暗背景上过于刺眼，这里按需生成一份暗色变体（保留九宫格标记线），
 * 绘制时根据当前主题选择，无需为每个消息重新设置背景。
 *
 * @author 舒新胜
 */
public class NinePatchImageIcon extends ImageIcon {

    private static final long serialVersionUID = -5004430700627593660L;

    /**
     * 九宫格标记线宽度，调色时需要保留这一圈像素
     */
    private static final int MARKER_WIDTH = 1;

    private final NinePatch lightPatch;

    private final BufferedImage source;

    private volatile NinePatch darkPatch;

    private volatile boolean darkResolved;

    public NinePatchImageIcon(URL urlRes) {
        this(readImage(urlRes));
    }

    public NinePatchImageIcon(BufferedImage bufferedImage) {
        this.source = bufferedImage;
        this.lightPatch = bufferedImage == null ? null : NinePatch.load(bufferedImage, true, true);
    }

    private static boolean isMarkerPixel(int x, int y, int width, int height) {
        return x < MARKER_WIDTH || y < MARKER_WIDTH
                || x >= width - MARKER_WIDTH || y >= height - MARKER_WIDTH;
    }

    private static int maxChannelDiff(int red, int green, int blue) {
        int max = Math.max(red, Math.max(green, blue));
        int min = Math.min(red, Math.min(green, blue));
        return max - min;
    }

    private static BufferedImage readImage(URL url) {
        if (url == null) {
            return null;
        }
        try {
            return ImageIO.read(url);
        } catch (IOException e) {
            e.printStackTrace();
            return null;
        }
    }

    @Override
    public synchronized void paintIcon(Component c, Graphics g, int x, int y) {
        NinePatch patch = resolvePatch();
        if (patch == null) {
            return;
        }
        patch.draw((Graphics2D) g, 0, 0, c.getWidth(), c.getHeight());
    }

    /**
     * 当前主题下应使用的九宫格
     */
    private NinePatch resolvePatch() {
        if (!ThemeManager.isDark() || source == null) {
            return lightPatch;
        }
        if (!darkResolved) {
            synchronized (this) {
                if (!darkResolved) {
                    darkPatch = buildDarkPatch();
                    darkResolved = true;
                }
            }
        }
        return darkPatch != null ? darkPatch : lightPatch;
    }

    /**
     * 生成暗色气泡：只处理低饱和度像素，绿色气泡保持原样
     */
    private NinePatch buildDarkPatch() {
        int width = source.getWidth();
        int height = source.getHeight();
        BufferedImage dark = new BufferedImage(width, height, BufferedImage.TYPE_INT_ARGB);
        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {
                int argb = source.getRGB(x, y);
                int alpha = (argb >>> 24) & 0xFF;
                if (alpha == 0 || isMarkerPixel(x, y, width, height)) {
                    dark.setRGB(x, y, argb);
                    continue;
                }
                int red = (argb >> 16) & 0xFF;
                int green = (argb >> 8) & 0xFF;
                int blue = argb & 0xFF;
                if (maxChannelDiff(red, green, blue) > 28) {
                    dark.setRGB(x, y, argb);
                    continue;
                }
                int luminance = (int) (0.299 * red + 0.587 * green + 0.114 * blue);
                int value = Math.min(96, 42 + (int) ((255 - luminance) * 0.7));
                dark.setRGB(x, y, (alpha << 24) | (value << 16) | (value << 8) | value);
            }
        }
        return NinePatch.load(dark, true, true);
    }
}