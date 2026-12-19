package cn.shu.wechat.swing.theme;

import javax.swing.*;
import java.awt.*;
import java.awt.image.BufferedImage;

/**
 * 主题感知图标。
 * 深色主题下，深色描边的单色图标在暗背景上几乎不可见，这里在首次需要时自动生成一份"反相"
 * 变体（只处理低饱和度像素，彩色图标保持原样），绘制时按当前主题选择使用哪一份。
 * 这样组件只需要正常 setIcon，切换主题后无需重新设置图标。
 *
 * @author 舒新胜
 */
public class ThemeImageIcon extends ImageIcon {

    private static final long serialVersionUID = 1L;

    /**
     * 判断单色图标时允许的最大饱和差
     */
    private static final int GRAY_SATURATION = 28;

    /**
     * 深色图标判定阈值：平均亮度低于该值认为是深色描边图标
     */
    private static final int DARK_LUMINANCE = 150;

    private final ImageIcon light;

    private volatile ImageIcon dark;

    private volatile boolean darkResolved;

    public ThemeImageIcon(ImageIcon light) {
        this.light = light;
        if (light != null) {
            setImage(light.getImage());
            setDescription(light.getDescription());
        }
    }

    private static int maxChannelDiff(int red, int green, int blue) {
        int max = Math.max(red, Math.max(green, blue));
        int min = Math.min(red, Math.min(green, blue));
        return max - min;
    }

    private static int luminance(int red, int green, int blue) {
        return (int) (0.299 * red + 0.587 * green + 0.114 * blue);
    }

    private static BufferedImage toBufferedImage(Image image) {
        if (image instanceof BufferedImage bufferedImage) {
            return bufferedImage;
        }
        int width = image.getWidth(null);
        int height = image.getHeight(null);
        if (width <= 0 || height <= 0) {
            return null;
        }
        BufferedImage result = new BufferedImage(width, height, BufferedImage.TYPE_INT_ARGB);
        Graphics2D graphics = result.createGraphics();
        graphics.drawImage(image, 0, 0, null);
        graphics.dispose();
        return result;
    }

    @Override
    public void paintIcon(Component c, Graphics g, int x, int y) {
        ImageIcon target = resolve();
        if (target != null) {
            target.paintIcon(c, g, x, y);
        }
    }

    @Override
    public Image getImage() {
        ImageIcon target = resolve();
        return target != null ? target.getImage() : super.getImage();
    }

    @Override
    public int getIconWidth() {
        return light != null ? light.getIconWidth() : super.getIconWidth();
    }

    @Override
    public int getIconHeight() {
        return light != null ? light.getIconHeight() : super.getIconHeight();
    }

    /**
     * 当前主题下应绘制的图标
     */
    private ImageIcon resolve() {
        if (light == null) {
            return null;
        }
        if (!ThemeManager.isDark()) {
            return light;
        }
        if (!darkResolved) {
            synchronized (this) {
                if (!darkResolved) {
                    dark = buildDarkVariant();
                    darkResolved = true;
                }
            }
        }
        return dark != null ? dark : light;
    }

    /**
     * 生成深色主题下的变体；图标本身不是深色单色图标时返回 null（沿用原图）
     */
    private ImageIcon buildDarkVariant() {
        Image image = light.getImage();
        if (image == null) {
            return null;
        }
        BufferedImage source = toBufferedImage(image);
        if (source == null) {
            return null;
        }
        int width = source.getWidth();
        int height = source.getHeight();
        long totalLuminance = 0;
        int opaqueCount = 0;
        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {
                int argb = source.getRGB(x, y);
                int alpha = (argb >>> 24) & 0xFF;
                if (alpha == 0) {
                    continue;
                }
                int red = (argb >> 16) & 0xFF;
                int green = (argb >> 8) & 0xFF;
                int blue = argb & 0xFF;
                if (maxChannelDiff(red, green, blue) > GRAY_SATURATION) {
                    continue;
                }
                totalLuminance += luminance(red, green, blue);
                opaqueCount++;
            }
        }
        if (opaqueCount == 0 || totalLuminance / opaqueCount >= DARK_LUMINANCE) {
            return null;
        }

        BufferedImage inverted = new BufferedImage(width, height, BufferedImage.TYPE_INT_ARGB);
        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {
                int argb = source.getRGB(x, y);
                int alpha = (argb >>> 24) & 0xFF;
                if (alpha == 0) {
                    continue;
                }
                int red = (argb >> 16) & 0xFF;
                int green = (argb >> 8) & 0xFF;
                int blue = argb & 0xFF;
                if (maxChannelDiff(red, green, blue) > GRAY_SATURATION) {
                    inverted.setRGB(x, y, argb);
                    continue;
                }
                int value = 255 - luminance(red, green, blue);
                // 暗背景上压低一点亮度，避免图标发白发飘
                value = Math.min(245, (int) (value * 0.86) + 24);
                inverted.setRGB(x, y, (alpha << 24) | (value << 16) | (value << 8) | value);
            }
        }
        return new ImageIcon(inverted);
    }
}