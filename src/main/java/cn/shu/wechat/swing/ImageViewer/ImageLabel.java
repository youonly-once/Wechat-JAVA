package cn.shu.wechat.swing.ImageViewer;


import javax.swing.*;
import java.awt.*;
import java.awt.event.*;
import java.awt.geom.Rectangle2D;

/**
 * 图片查看器中的图片绘制组件。
 * <p>
 * 直接按「适配比例 + 缩放倍数」的仿射变换绘制原图，不再为每个缩放级别生成整张位图：
 * 内存占用只剩原图本身，缩放/拖拽时只重绘可见区域，避免卡顿和内存暴涨。
 * 大图按控件尺寸等比缩小展示，小图保持原始尺寸不放大。
 *
 * @author song
 */
public class ImageLabel extends JLabel {

    /**
     * 相对适配比例的最大放大倍数
     */
    private static final float MAX_ZOOM = 5.0F;
    /**
     * 相对适配比例的最小缩小倍数
     */
    private static final float MIN_ZOOM = 0.1F;
    /**
     * 回正到适配尺寸的容差
     */
    private static final float ZOOM_SNAP = 0.05F;
    /**
     * 切图淡入时长（毫秒）
     */
    private static final int FADE_DURATION = 140;
    private static final int FADE_INTERVAL = 16;

    private Image sourceImage;
    /**
     * 用户缩放倍数，1.0 表示按窗口适配
     */
    private float zoom = 1.0F;
    /**
     * 顺时针旋转角度，只取 0/90/180/270
     */
    private int rotation;
    /**
     * 相对居中位置的平移量
     */
    private int offsetX;
    private int offsetY;
    private int lastX;
    private int lastY;

    /**
     * 切图淡入进度，1.0 表示完全显示
     */
    private float fade = 1.0F;
    private Timer fadeTimer;

    /**
     * 缩放倍数变化回调，用于刷新页码区域的缩放比例
     */
    private Runnable zoomChangedListener;

    public ImageLabel() {
        setHorizontalAlignment(CENTER);
        setVerticalAlignment(CENTER);
        setOpaque(false);
        setForeground(new Color(0xD5D5D5));
        setListeners();
    }

    private void setListeners() {
        addComponentListener(new ComponentAdapter() {
            @Override
            public void componentResized(ComponentEvent e) {
                clampOffsets();
                repaint();
            }
        });

        MouseAdapter listener = new MouseAdapter() {
            @Override
            public void mouseWheelMoved(MouseWheelEvent e) {
                scaleImage(e.getWheelRotation() < 0 ? 0.15F : -0.15F);
            }

            @Override
            public void mousePressed(MouseEvent e) {
                lastX = e.getX();
                lastY = e.getY();
            }

            @Override
            public void mouseDragged(MouseEvent e) {
                if (!SwingUtilities.isLeftMouseButton(e) || sourceImage == null) {
                    return;
                }
                int oldX = offsetX;
                int oldY = offsetY;
                offsetX += e.getX() - lastX;
                offsetY += e.getY() - lastY;
                lastX = e.getX();
                lastY = e.getY();
                clampOffsets();
                // 图片没有超出窗口时平移不会生效，避免无意义的整块重绘
                if (offsetX != oldX || offsetY != oldY) {
                    repaint();
                }
            }
        };

        addMouseWheelListener(listener);
        addMouseMotionListener(listener);
        addMouseListener(listener);
    }

    /**
     * 设置要显示的图片，同时重置缩放、平移状态并做一次淡入
     */
    public void setSourceImage(Image image) {
        if (this.sourceImage == image && image != null) {
            return;
        }
        clearImage();
        setText(null);
        this.sourceImage = image;
        this.zoom = 1.0F;
        this.rotation = 0;
        this.offsetX = 0;
        this.offsetY = 0;
        startFadeIn();
        notifyZoomChanged();
        repaint();
    }

    /**
     * 当前是否已加载可显示的图片
     */
    public boolean hasImage() {
        return sourceImage != null && getText() == null;
    }

    /**
     * 顺时针旋转 90 度
     */
    public void rotateClockwise() {
        if (sourceImage == null) {
            return;
        }
        rotation = (rotation + 90) % 360;
        // 旋转后原平移量的方向已失效，回到居中位置再按新的显示尺寸收敛
        offsetX = 0;
        offsetY = 0;
        clampOffsets();
        repaint();
    }

    /**
     * 显示占位提示（例如图片文件已失效）
     */
    public void showMessage(String message) {
        clearImage();
        setText(message);
        setHorizontalAlignment(CENTER);
        setVerticalAlignment(CENTER);
        repaint();
    }

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        if (sourceImage == null || getText() != null) {
            return;
        }
        int viewWidth = getWidth();
        int viewHeight = getHeight();
        int imageWidth = sourceImage.getWidth(null);
        int imageHeight = sourceImage.getHeight(null);
        if (viewWidth <= 0 || viewHeight <= 0 || imageWidth <= 0 || imageHeight <= 0) {
            return;
        }

        int rotateWidth = rotatedWidth(imageWidth, imageHeight);
        int rotateHeight = rotatedHeight(imageWidth, imageHeight);
        double scale = fitScale(viewWidth, viewHeight, rotateWidth, rotateHeight) * zoom;
        int drawWidth = (int) Math.round(rotateWidth * scale);
        int drawHeight = (int) Math.round(rotateHeight * scale);
        int drawX = (viewWidth - drawWidth) / 2 + offsetX;
        int drawY = (viewHeight - drawHeight) / 2 + offsetY;

        Graphics2D g2d = (Graphics2D) g.create();
        // 只绘制图片与视口相交的那部分，大图高倍放大时也不用处理视口外的像素
        Rectangle2D visible = new Rectangle2D.Double(drawX, drawY, drawWidth, drawHeight)
                .createIntersection(new Rectangle2D.Double(0, 0, viewWidth, viewHeight));
        if (visible.isEmpty()) {
            g2d.dispose();
            return;
        }
        g2d.clip(visible);

        g2d.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
        g2d.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_SPEED);
        if (fade < 1.0F) {
            g2d.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, fade));
        }
        // 以旋转后矩形的中心为原点，先定位再按旋转角度绘制原图
        g2d.translate(drawX + drawWidth / 2.0, drawY + drawHeight / 2.0);
        g2d.rotate(Math.toRadians(rotation));
        g2d.scale(scale, scale);
        g2d.translate(-imageWidth / 2.0, -imageHeight / 2.0);
        g2d.drawImage(sourceImage, 0, 0, null);
        g2d.dispose();
    }

    /**
     * 限制平移范围，图片比窗口小时保持居中，比窗口大时不脱离窗口边缘
     */
    private void clampOffsets() {
        if (sourceImage == null) {
            offsetX = 0;
            offsetY = 0;
            return;
        }
        int viewWidth = getWidth();
        int viewHeight = getHeight();
        int imageWidth = sourceImage.getWidth(null);
        int imageHeight = sourceImage.getHeight(null);
        if (viewWidth <= 0 || viewHeight <= 0 || imageWidth <= 0 || imageHeight <= 0) {
            return;
        }
        int rotateWidth = rotatedWidth(imageWidth, imageHeight);
        int rotateHeight = rotatedHeight(imageWidth, imageHeight);
        double scale = fitScale(viewWidth, viewHeight, rotateWidth, rotateHeight) * zoom;
        int drawWidth = (int) Math.round(rotateWidth * scale);
        int drawHeight = (int) Math.round(rotateHeight * scale);

        if (drawWidth <= viewWidth) {
            offsetX = 0;
        } else {
            int maxOffset = (drawWidth - viewWidth) / 2;
            offsetX = Math.max(-maxOffset, Math.min(maxOffset, offsetX));
        }
        if (drawHeight <= viewHeight) {
            offsetY = 0;
        } else {
            int maxOffset = (drawHeight - viewHeight) / 2;
            offsetY = Math.max(-maxOffset, Math.min(maxOffset, offsetY));
        }
    }

    /**
     * 按增量缩放图片，增加负数表示缩小
     */
    public void scaleImage(float increment) {
        if (sourceImage == null) {
            return;
        }
        float newZoom = zoom + increment;
        if (Math.abs(newZoom - 1.0F) < ZOOM_SNAP) {
            newZoom = 1.0F;
        }
        newZoom = Math.max(MIN_ZOOM, Math.min(MAX_ZOOM, newZoom));
        if (Math.abs(newZoom - zoom) < 0.001F) {
            return;
        }
        zoom = newZoom;
        clampOffsets();
        repaint();
        notifyZoomChanged();
    }

    public float getZoom() {
        return zoom;
    }

    public void setZoomChangedListener(Runnable zoomChangedListener) {
        this.zoomChangedListener = zoomChangedListener;
    }

    private void notifyZoomChanged() {
        if (zoomChangedListener != null) {
            zoomChangedListener.run();
        }
    }

    /**
     * 计算图片适配控件的基准比例：大图缩小，小图不放大
     */
    private double fitScale(int viewWidth, int viewHeight, int imageWidth, int imageHeight) {
        return Math.min(1.0, Math.min(viewWidth / (double) imageWidth, viewHeight / (double) imageHeight));
    }

    /**
     * 旋转 90/270 度后图片的显示宽度
     */
    private int rotatedWidth(int imageWidth, int imageHeight) {
        return rotation % 180 == 0 ? imageWidth : imageHeight;
    }

    /**
     * 旋转 90/270 度后图片的显示高度
     */
    private int rotatedHeight(int imageWidth, int imageHeight) {
        return rotation % 180 == 0 ? imageHeight : imageWidth;
    }

    private void startFadeIn() {
        stopFade();
        fade = 0.0F;
        fadeTimer = new Timer(FADE_INTERVAL, e -> {
            fade += (float) FADE_INTERVAL / FADE_DURATION;
            if (fade >= 1.0F) {
                fade = 1.0F;
                stopFade();
            }
            repaint();
        });
        fadeTimer.start();
    }

    private void stopFade() {
        if (fadeTimer != null) {
            fadeTimer.stop();
            fadeTimer = null;
        }
    }

    /**
     * 释放图片资源
     */
    public void clearImage() {
        stopFade();
        fade = 1.0F;
        if (sourceImage != null) {
            sourceImage.flush();
        }
        sourceImage = null;
    }
}