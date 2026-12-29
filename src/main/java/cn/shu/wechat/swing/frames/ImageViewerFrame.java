package cn.shu.wechat.swing.frames;

import cn.shu.wechat.swing.ImageViewer.ImageGroupSource;
import cn.shu.wechat.swing.ImageViewer.ImageLabel;
import cn.shu.wechat.swing.components.*;
import cn.shu.wechat.utils.*;
import lombok.extern.log4j.Log4j2;

import javax.imageio.ImageIO;
import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.border.LineBorder;
import java.awt.*;
import java.awt.event.*;
import java.awt.geom.Arc2D;
import java.awt.geom.Line2D;
import java.awt.image.BufferedImage;
import java.io.*;
import java.util.HashSet;
import java.util.Set;


/**
 * 图片查看器。
 * <p>
 * 深色沉浸式界面，支持一组图片左右翻页：浏览顺序与消息顺序一致，同一张图片被多次发送时依次展示。
 * 翻到当前已加载图片的头部后，会继续从数据库加载更早的图片，因此不受聊天面板已加载消息条数的限制。
 *
 * @author song
 */
@Log4j2
public class ImageViewerFrame extends JFrame {
    private static final Color VIEWER_BACKGROUND = new Color(0x1B1B1B);
    private static final Color CHROME_BACKGROUND = new Color(0x242424);
    private static final Color CHROME_BORDER = new Color(0x3A3A3A);
    private static final Color TITLE_COLOR = new Color(0xB4B4B4);
    private static final Color GLYPH_COLOR = new Color(0xE8E8E8);
    private static final Color NAV_BUTTON_BASE = new Color(0, 0, 0, 115);
    private static final Color NAV_BUTTON_BORDER = new Color(255, 255, 255, 36);
    private static final Color NAV_BUTTON_HOVER = new Color(0, 0, 0, 175);
    private static final Color NAV_BUTTON_PRESSED = new Color(0, 0, 0, 220);
    private static final Color WINDOW_BUTTON_HOVER = new Color(255, 255, 255, 30);
    private static final Color WINDOW_BUTTON_PRESSED = new Color(255, 255, 255, 50);
    private static final Color CLOSE_BUTTON_HOVER = new Color(0xC42B1C);
    private static final Color CLOSE_BUTTON_PRESSED = new Color(0xA32316);
    private static final Color COUNTER_BACKGROUND = new Color(0, 0, 0, 140);
    private static final Color COUNTER_TEXT = new Color(0xEBEBEB);

    private static final int CONTROL_PANEL_HEIGHT = 44;
    private static final int WINDOW_BUTTON_WIDTH = 46;
    private static final int WINDOW_BUTTON_HEIGHT = 32;
    private static final float WINDOW_BUTTON_GLYPH_RATIO = 0.6F;
    private static final int NAV_BUTTON_SIZE = 64;
    private static final int NAV_MARGIN = 24;
    private static final int ROTATE_BUTTON_SIZE = 46;
    private static final int COUNTER_WIDTH = 220;
    private static final int COUNTER_HEIGHT = 24;
    private static final int COUNTER_BOTTOM_MARGIN = 14;
    /**
     * 首次打开时的窗口尺寸占可用桌面的比例
     */
    private static final double INITIAL_WIDTH_RATIO = 0.66;
    private static final double INITIAL_HEIGHT_RATIO = 0.8;
    /**
     * 窗口边缘可拖拽调整大小的感应宽度
     */
    private static final int RESIZE_BORDER = 6;

    private static final int EDGE_NONE = 0;
    private static final int EDGE_NORTH = 1;
    private static final int EDGE_SOUTH = 1 << 1;
    private static final int EDGE_WEST = 1 << 2;
    private static final int EDGE_EAST = 1 << 3;

    private final Point origin = new Point();
    private int minWidth;
    private int minHeight;
    /**
     * 首次打开时的固定尺寸
     */
    private int initialWidth;
    private int initialHeight;

    private final ImageLabel imageLabel = new ImageLabel();
    private final JLayeredPane imageLayer = new JLayeredPane();
    private final CounterPill counterLabel = new CounterPill();
    private OverlayButton prevButton;
    private OverlayButton nextButton;
    private OverlayButton rotateButton;
    private OverlayButton minButton;
    private OverlayButton maxButton;
    private OverlayButton closeButton;
    private JLabel titleLabel;
    private JPanel controlPanel;
    private RCPopupMenu popupMenu;
    private JMenuItem saveAsItem;
    private JMenuItem copyItem;
    private boolean windowMax;
    private Rectangle desktopBounds;
    private Rectangle normalBounds;
    private ResizeHandler resizeHandler;
    private int resizeEdge = EDGE_NONE;
    private Point resizePressPoint;
    private Rectangle resizePressBounds;

    private ImageGroupSource source;

    /**
     * 图片加载请求代次，防止快速翻页时旧图异步返回后覆盖新图
     */
    private int requestGeneration;

    /**
     * 已经用系统看图程序打开过的图片路径，避免反复翻页时重复拉起外部程序
     */
    private final Set<String> externallyOpenedPaths = new HashSet<>();

    private boolean disposed;

    private ImageViewerFrame() {
        initBounds();
        initSize();
        initComponents();
        initView();
        setListeners();
        applyInitialBounds();
    }

    /**
     * 打开单张图片
     */
    public static void topShow(String imagePath) throws IOException {
        topShow(ImageGroupSource.single(imagePath));
    }

    /**
     * 打开一组图片，显示组内当前位置
     */
    public static void topShow(ImageGroupSource source) {
        new ImageViewerFrame().open(source);
    }

    public static ImageViewerFrame getInstance() {
        return new ImageViewerFrame();
    }

    /**
     * 打开单张内存图片（图表、大头像等）
     */
    public void topShow(Image image) {
        open(ImageGroupSource.single(image));
    }

    private void open(ImageGroupSource source) {
        this.source = source;
        setVisible(true);
        renderCurrent();
    }

    private void initSize() {
        // 窗口可拖拽缩放到的最小尺寸
        minWidth = 360;
        minHeight = 320;

        // 首次打开的固定尺寸：约占可用桌面的 66% × 80%，之后由用户自己调整
        initialWidth = Math.max(minWidth, (int) Math.round(desktopBounds.width * INITIAL_WIDTH_RATIO));
        initialHeight = Math.max(minHeight, (int) Math.round(desktopBounds.height * INITIAL_HEIGHT_RATIO));
    }

    private void initBounds() {
        // 去除任务栏后的可用桌面区域
        desktopBounds = GraphicsEnvironment.getLocalGraphicsEnvironment().getMaximumWindowBounds();
    }

    /**
     * 首次打开使用固定的较大尺寸并居中展示，翻页不再随图片尺寸变化
     */
    private void applyInitialBounds() {
        setSize(initialWidth, initialHeight);
        setLocation(desktopBounds.x + Math.max(0, (desktopBounds.width - initialWidth) / 2),
                desktopBounds.y + Math.max(0, (desktopBounds.height - initialHeight) / 2));
        normalBounds = getBounds();
    }

    private void initComponents() {
        popupMenu = new RCPopupMenu();
        copyItem = new JMenuItem("复制");
        saveAsItem = new JMenuItem("另存为");
        Cursor handCursor = new Cursor(Cursor.HAND_CURSOR);
        for (JMenuItem item : new JMenuItem[]{saveAsItem, copyItem}) {
            item.setUI(new RCMainOperationMenuItemUI());
            item.setCursor(handCursor);
        }
        saveAsItem.setIcon(LineIcons.saveAs());
        copyItem.setIcon(LineIcons.copy());

        popupMenu.add(saveAsItem);
        popupMenu.add(copyItem);

        setIconImage(IconUtil.getIcon(this, "/image/ic_launcher.png").getImage());

        prevButton = new OverlayButton(NAV_BUTTON_SIZE, NAV_BUTTON_SIZE, true,
                NAV_BUTTON_HOVER, NAV_BUTTON_PRESSED, GLYPH_COLOR, ImageViewerFrame::paintChevronLeft);
        prevButton.setBaseBackground(NAV_BUTTON_BASE);
        prevButton.setBorderColor(NAV_BUTTON_BORDER);
        prevButton.setGlyphRatio(0.58F);
        prevButton.setToolTipText("上一张");
        nextButton = new OverlayButton(NAV_BUTTON_SIZE, NAV_BUTTON_SIZE, true,
                NAV_BUTTON_HOVER, NAV_BUTTON_PRESSED, GLYPH_COLOR, ImageViewerFrame::paintChevronRight);
        nextButton.setBaseBackground(NAV_BUTTON_BASE);
        nextButton.setBorderColor(NAV_BUTTON_BORDER);
        nextButton.setGlyphRatio(0.58F);
        nextButton.setToolTipText("下一张");
        prevButton.setVisible(false);
        nextButton.setVisible(false);

        rotateButton = new OverlayButton(ROTATE_BUTTON_SIZE, ROTATE_BUTTON_SIZE, true,
                NAV_BUTTON_HOVER, NAV_BUTTON_PRESSED, GLYPH_COLOR, ImageViewerFrame::paintRotateGlyph);
        rotateButton.setBaseBackground(NAV_BUTTON_BASE);
        rotateButton.setBorderColor(NAV_BUTTON_BORDER);
        rotateButton.setGlyphRatio(0.7F);
        rotateButton.setToolTipText("旋转 90°（R）");
        rotateButton.setVisible(false);

        counterLabel.setVisible(false);

        if (OSUtil.getOsType() == OSUtil.Windows) {
            setUndecorated(true);
            getRootPane().setBorder(new LineBorder(CHROME_BORDER));

            minButton = new OverlayButton(WINDOW_BUTTON_WIDTH, WINDOW_BUTTON_HEIGHT, false,
                    WINDOW_BUTTON_HOVER, WINDOW_BUTTON_PRESSED,
                    GLYPH_COLOR, ImageViewerFrame::paintMinGlyph);
            minButton.setGlyphRatio(WINDOW_BUTTON_GLYPH_RATIO);
            minButton.setToolTipText("最小化");
            maxButton = new OverlayButton(WINDOW_BUTTON_WIDTH, WINDOW_BUTTON_HEIGHT, false,
                    WINDOW_BUTTON_HOVER, WINDOW_BUTTON_PRESSED,
                    GLYPH_COLOR, ImageViewerFrame::paintMaxGlyph);
            maxButton.setGlyphRatio(WINDOW_BUTTON_GLYPH_RATIO);
            maxButton.setToolTipText("最大化");
            closeButton = new OverlayButton(WINDOW_BUTTON_WIDTH, WINDOW_BUTTON_HEIGHT, false,
                    CLOSE_BUTTON_HOVER, CLOSE_BUTTON_PRESSED,
                    GLYPH_COLOR, ImageViewerFrame::paintCloseGlyph);
            closeButton.setGlyphRatio(WINDOW_BUTTON_GLYPH_RATIO);
            closeButton.setToolTipText("关闭");

            titleLabel = new JLabel();
            titleLabel.setFont(FontUtil.getDefaultFont(14));
            titleLabel.setForeground(TITLE_COLOR);
            titleLabel.setBorder(new EmptyBorder(0, 16, 0, 0));

            JPanel windowButtons = new JPanel(new FlowLayout(FlowLayout.RIGHT, 6, 6));
            windowButtons.setOpaque(false);
            windowButtons.setBorder(new EmptyBorder(0, 0, 0, 10));
            windowButtons.add(minButton);
            windowButtons.add(maxButton);
            windowButtons.add(closeButton);

            controlPanel = new JPanel(new BorderLayout());
            controlPanel.setOpaque(true);
            controlPanel.setBackground(CHROME_BACKGROUND);
            controlPanel.setPreferredSize(new Dimension(100, CONTROL_PANEL_HEIGHT));
            controlPanel.add(titleLabel, BorderLayout.CENTER);
            controlPanel.add(windowButtons, BorderLayout.EAST);
        }
    }

    private void initView() {
        getContentPane().setBackground(VIEWER_BACKGROUND);
        // 由内容面板负责深色背景，图片层保持透明
        imageLayer.setOpaque(false);

        imageLayer.setLayout(null);
        imageLayer.add(imageLabel, Integer.valueOf(0));
        imageLayer.add(prevButton, Integer.valueOf(1));
        imageLayer.add(nextButton, Integer.valueOf(1));
        imageLayer.add(rotateButton, Integer.valueOf(1));
        imageLayer.add(counterLabel, Integer.valueOf(1));
        imageLayer.addComponentListener(new ComponentAdapter() {
            @Override
            public void componentResized(ComponentEvent e) {
                layoutOverlay();
            }
        });

        if (controlPanel != null) {
            add(controlPanel, BorderLayout.NORTH);

            // 无系统边框的窗口自己实现边缘拖拽调整大小
            resizeHandler = new ResizeHandler();
            setGlassPane(resizeHandler);
            resizeHandler.setVisible(true);
        }
        add(imageLayer, BorderLayout.CENTER);
    }

    /**
     * 图片铺满窗口，翻页按钮与页码悬浮在图片上方
     */
    private void layoutOverlay() {
        int width = imageLayer.getWidth();
        int height = imageLayer.getHeight();
        imageLabel.setBounds(0, 0, width, height);

        int buttonY = (height - NAV_BUTTON_SIZE) / 2;
        prevButton.setBounds(NAV_MARGIN, buttonY, NAV_BUTTON_SIZE, NAV_BUTTON_SIZE);
        nextButton.setBounds(width - NAV_MARGIN - NAV_BUTTON_SIZE, buttonY, NAV_BUTTON_SIZE, NAV_BUTTON_SIZE);
        // 旋转按钮固定在右下角，避开居中的页码胶囊
        rotateButton.setBounds(width - NAV_MARGIN - ROTATE_BUTTON_SIZE,
                height - COUNTER_BOTTOM_MARGIN - ROTATE_BUTTON_SIZE,
                ROTATE_BUTTON_SIZE, ROTATE_BUTTON_SIZE);
        // 页码只占中间一小块区域，避免遮挡图片的拖拽与滚轮缩放
        counterLabel.setBounds((width - COUNTER_WIDTH) / 2,
                height - COUNTER_HEIGHT - COUNTER_BOTTOM_MARGIN, COUNTER_WIDTH, COUNTER_HEIGHT);
    }

    private void setListeners() {
        imageLabel.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                if (e.getButton() == MouseEvent.BUTTON3) {
                    updateMenuState();
                    popupMenu.show(imageLabel, e.getX(), e.getY());
                }
            }
        });

        imageLabel.setZoomChangedListener(this::updateNavigation);

        prevButton.setAction(this::goPrev);
        nextButton.setAction(this::goNext);
        rotateButton.setAction(imageLabel::rotateClockwise);

        copyItem.addActionListener(e -> {
            ExecutorServiceUtil.getGlobalExecutorService().submit(() -> {
                String imagePath = source == null ? null : source.getCurrentPath();
                if (imagePath == null) {
                    return;
                }
                ClipboardUtil.copyImage(imagePath);
            });
        });
        saveAsItem.addActionListener(e -> saveAs());

        bindKey(KeyStroke.getKeyStroke(KeyEvent.VK_LEFT, 0), "image-viewer-prev", this::goPrev);
        bindKey(KeyStroke.getKeyStroke(KeyEvent.VK_RIGHT, 0), "image-viewer-next", this::goNext);
        bindKey(KeyStroke.getKeyStroke(KeyEvent.VK_R, 0), "image-viewer-rotate", imageLabel::rotateClockwise);
        bindKey(KeyStroke.getKeyStroke(KeyEvent.VK_ESCAPE, 0), "image-viewer-close", this::dispose);

        if (OSUtil.getOsType() == OSUtil.Windows) {
            closeButton.setAction(this::dispose);
            maxButton.setAction(this::maxOrRestoreWindow);
            minButton.setAction(() -> setExtendedState(JFrame.ICONIFIED));

            MouseAdapter dragAdapter = new MouseAdapter() {
                @Override
                public void mouseClicked(MouseEvent e) {
                    if (e.getClickCount() >= 2) {
                        maxOrRestoreWindow();
                    }
                }

                @Override
                public void mousePressed(MouseEvent e) {
                    // 当鼠标按下的时候获得窗口当前的位置
                    origin.x = e.getX();
                    origin.y = e.getY();
                }
            };

            MouseMotionListener dragMotionListener = new MouseMotionAdapter() {
                @Override
                public void mouseDragged(MouseEvent e) {
                    // 当鼠标拖动时获取窗口当前位置
                    Point p = getLocation();
                    setLocation(p.x + e.getX() - origin.x, p.y + e.getY() - origin.y);
                }
            };

            controlPanel.addMouseListener(dragAdapter);
            controlPanel.addMouseMotionListener(dragMotionListener);
            titleLabel.addMouseListener(dragAdapter);
            titleLabel.addMouseMotionListener(dragMotionListener);
            // 图片区域内拖拽用于平移缩放后的图片，不再同时移动窗口；双击仍然切换最大化
            imageLabel.addMouseListener(new MouseAdapter() {
                @Override
                public void mouseClicked(MouseEvent e) {
                    if (e.getClickCount() >= 2) {
                        maxOrRestoreWindow();
                    }
                }
            });

            this.addMouseListener(dragAdapter);
            this.addMouseMotionListener(dragMotionListener);
        }
    }

    private void bindKey(KeyStroke keyStroke, String actionKey, Runnable action) {
        rootPane.getInputMap(JComponent.WHEN_IN_FOCUSED_WINDOW).put(keyStroke, actionKey);
        rootPane.getActionMap().put(actionKey, new AbstractAction() {
            @Override
            public void actionPerformed(ActionEvent e) {
                action.run();
            }
        });
    }

    private void goPrev() {
        if (source == null) {
            return;
        }
        if (source.hasPrev()) {
            source.movePrev();
            renderCurrent();
        } else if (source.canLoadOlder()) {
            loadOlderThenPrev();
        }
    }

    private void goNext() {
        if (source == null) {
            return;
        }
        if (source.hasNext()) {
            source.moveNext();
            renderCurrent();
        }
    }

    /**
     * 已加载的图片翻到头后，从数据库补一批更早的图片再翻页
     */
    private void loadOlderThenPrev() {
        final ImageGroupSource current = source;
        current.setLoadingOlder(true);
        updateNavigation();
        ExecutorServiceUtil.getGlobalExecutorService().submit(() -> {
            ImageGroupSource.OlderResult result = null;
            try {
                result = current.queryOlder();
            } catch (Exception e) {
                log.error("加载更早的图片失败", e);
            }
            ImageGroupSource.OlderResult finalResult = result;
            SwingUtilities.invokeLater(() -> {
                if (disposed) {
                    return;
                }
                int added = current.applyOlder(finalResult);
                current.setLoadingOlder(false);
                if (added > 0) {
                    current.movePrev();
                    renderCurrent();
                } else {
                    updateNavigation();
                }
            });
        });
    }

    /**
     * 显示当前图片，图片读取放到后台线程
     */
    private void renderCurrent() {
        if (source == null) {
            return;
        }
        ImageGroupSource.ImageItem item = source.getCurrent();
        if (item == null) {
            return;
        }
        updateTitle();
        updateMenuState();
        updateNavigation();
        final int generation = ++requestGeneration;

        if (item.getImage() != null) {
            applyImage(item.getImage(), generation);
            return;
        }

        final File file = new File(item.getPath());
        ExecutorServiceUtil.getGlobalExecutorService().submit(() -> {
            BufferedImage image = null;
            boolean unsupported = false;
            if (file.exists() && file.length() > 0) {
                try {
                    image = ImageIO.read(file);
                } catch (IOException e) {
                    log.warn("读取图片失败：{}，{}", file.getAbsolutePath(), e.getMessage());
                } catch (RuntimeException e) {
                    // 部分损坏的图片会让解码器抛出非受检异常，这里兜底避免窗口一直空白
                    log.warn("读取图片失败：{}", file.getAbsolutePath(), e);
                }
                // 消息图片统一按 .gif 后缀保存，后缀不可信；ImageIO 解不出来说明是 WebP 等内置不支持的格式
                unsupported = image == null;
            }
            BufferedImage finalImage = image;
            boolean finalUnsupported = unsupported;
            SwingUtilities.invokeLater(() -> {
                if (finalUnsupported) {
                    openWithSystemViewer(file, generation);
                } else {
                    applyImage(finalImage, generation);
                }
            });
        });
    }

    /**
     * 内置解码器不支持的图片（例如后缀为 .gif 实际是 WebP）：窗口内给出提示，并改用系统看图程序打开
     */
    private void openWithSystemViewer(File file, int generation) {
        if (disposed || generation != requestGeneration) {
            return;
        }
        imageLabel.showMessage("该图片格式暂不支持预览，已用系统看图程序打开");
        updateNavigation();
        String path = file.getAbsolutePath();
        if (externallyOpenedPaths.add(path)) {
            FileUtil.openFileWithDefaultApplication(path);
        }
    }

    private void applyImage(Image image, int generation) {
        if (disposed || generation != requestGeneration) {
            if (image != null) {
                image.flush();
            }
            return;
        }
        if (image == null) {
            imageLabel.showMessage("图片已失效");
            updateNavigation();
            return;
        }
        // 窗口尺寸固定，图片始终居中显示
        imageLabel.setSourceImage(image);
    }

    private void updateTitle() {
        if (titleLabel == null || source == null) {
            return;
        }
        String path = source.getCurrentPath();
        titleLabel.setText(path == null ? "图片预览" : new File(path).getName());
    }

    private void updateMenuState() {
        saveAsItem.setEnabled(source != null && source.getCurrentPath() != null);
    }

    private void updateNavigation() {
        if (source == null) {
            return;
        }
        int total = source.size();
        boolean showPrev = total > 1 || source.hasOlderAvailable();
        prevButton.setVisible(showPrev);
        nextButton.setVisible(total > 1);
        counterLabel.setVisible(showPrev);
        prevButton.setEnabled(source.hasPrev() || source.canLoadOlder());
        nextButton.setEnabled(source.hasNext());
        rotateButton.setVisible(imageLabel.hasImage());

        StringBuilder text = new StringBuilder();
        if (source.isLoadingOlder()) {
            text.append("加载中...");
        } else {
            text.append(source.getIndex() + 1).append(" / ").append(total);
            float zoom = imageLabel.getZoom();
            if (Math.abs(zoom - 1.0F) >= 0.01F) {
                text.append("   ").append(Math.round(zoom * 100)).append("%");
            }
        }
        counterLabel.setText(text.toString());
    }

    private void saveAs() {
        String imagePath = source == null ? null : source.getCurrentPath();
        if (imagePath == null) {
            return;
        }
        JFileChooser chooser = FileChooserUtil.create();
        chooser.setFileSelectionMode(JFileChooser.FILES_ONLY);
        chooser.setDialogType(JFileChooser.SAVE_DIALOG);
        chooser.showDialog(this, "保存");
        File file = chooser.getSelectedFile();
        if (file == null) {
            return;
        }

        // 如果用户没有输入扩展名，自动加上扩展名
        String path = file.getAbsolutePath();
        int startPos = imagePath.lastIndexOf(".");
        String suffix = "";
        if (startPos > -1) {
            suffix = imagePath.substring(startPos);
        }
        if (path.indexOf(".") < 0) {
            path += suffix;
        }

        try (FileOutputStream outputStream = new FileOutputStream(path);
             FileInputStream inputStream = new FileInputStream(imagePath)) {
            byte[] buffer = new byte[2048];
            int len;
            while ((len = inputStream.read(buffer)) > -1) {
                outputStream.write(buffer, 0, len);
            }
        } catch (IOException e) {
            log.error("另存图片失败：{}", e.getMessage(), e);
        }
    }

    private void maxOrRestoreWindow() {
        if (windowMax) {
            ImageViewerFrame.this.setBounds(normalBounds);
            maxButton.setPainter(ImageViewerFrame::paintMaxGlyph);
            maxButton.setToolTipText("最大化");
            windowMax = false;
        } else {
            ImageViewerFrame.this.setBounds(desktopBounds);
            maxButton.setPainter(ImageViewerFrame::paintRestoreGlyph);
            maxButton.setToolTipText("向下还原");
            windowMax = true;
        }
    }

    @Override
    public void dispose() {
        if (disposed) {
            super.dispose();
            return;
        }
        disposed = true;
        requestGeneration++;
        source = null;
        imageLabel.clearImage();
        super.dispose();
    }

    @Override
    public void setVisible(boolean visible) {
        if (!visible) {
            dispose();
            return;
        }
        super.setVisible(visible);
    }

    // ------------------------------------------------------------------
    // 窗口边缘拖拽调整大小
    // ------------------------------------------------------------------

    /**
     * 透明玻璃层：只在窗口边缘一圈响应鼠标，其余区域直接穿透给下面的图片与按钮，
     * 让无系统边框的窗口也能像原生窗口一样拖拽边缘调整大小。
     */
    private final class ResizeHandler extends JComponent {
        private ResizeHandler() {
            setOpaque(false);
            MouseAdapter adapter = new MouseAdapter() {
                @Override
                public void mouseMoved(MouseEvent e) {
                    setCursor(resizeCursor(edgeAt(e.getX(), e.getY(), getWidth(), getHeight())));
                }

                @Override
                public void mouseExited(MouseEvent e) {
                    setCursor(null);
                }

                @Override
                public void mousePressed(MouseEvent e) {
                    if (!SwingUtilities.isLeftMouseButton(e) || windowMax) {
                        return;
                    }
                    resizeEdge = edgeAt(e.getX(), e.getY(), getWidth(), getHeight());
                    if (resizeEdge == EDGE_NONE) {
                        return;
                    }
                    resizePressPoint = e.getLocationOnScreen();
                    resizePressBounds = ImageViewerFrame.this.getBounds();
                }

                @Override
                public void mouseDragged(MouseEvent e) {
                    if (resizeEdge == EDGE_NONE || resizePressPoint == null || resizePressBounds == null) {
                        return;
                    }
                    Point current = e.getLocationOnScreen();
                    int dx = current.x - resizePressPoint.x;
                    int dy = current.y - resizePressPoint.y;
                    Rectangle bounds = new Rectangle(resizePressBounds);
                    if ((resizeEdge & EDGE_EAST) != 0) {
                        bounds.width = Math.max(minWidth, resizePressBounds.width + dx);
                    }
                    if ((resizeEdge & EDGE_SOUTH) != 0) {
                        bounds.height = Math.max(minHeight, resizePressBounds.height + dy);
                    }
                    if ((resizeEdge & EDGE_WEST) != 0) {
                        int width = Math.max(minWidth, resizePressBounds.width - dx);
                        bounds.x = resizePressBounds.x + resizePressBounds.width - width;
                        bounds.width = width;
                    }
                    if ((resizeEdge & EDGE_NORTH) != 0) {
                        int height = Math.max(minHeight, resizePressBounds.height - dy);
                        bounds.y = resizePressBounds.y + resizePressBounds.height - height;
                        bounds.height = height;
                    }
                    ImageViewerFrame.this.setBounds(bounds);
                }

                @Override
                public void mouseReleased(MouseEvent e) {
                    if (resizeEdge == EDGE_NONE) {
                        return;
                    }
                    resizeEdge = EDGE_NONE;
                    resizePressPoint = null;
                    resizePressBounds = null;
                    normalBounds = ImageViewerFrame.this.getBounds();
                }
            };
            addMouseListener(adapter);
            addMouseMotionListener(adapter);
        }

        @Override
        public boolean contains(int x, int y) {
            // 只有指针落在边缘感应区内才把事件交给玻璃层，其它位置继续穿透
            return !windowMax && edgeAt(x, y, getWidth(), getHeight()) != EDGE_NONE;
        }
    }

    private static int edgeAt(int x, int y, int width, int height) {
        if (width <= 0 || height <= 0) {
            return EDGE_NONE;
        }
        int edge = EDGE_NONE;
        if (x <= RESIZE_BORDER) {
            edge |= EDGE_WEST;
        } else if (x >= width - RESIZE_BORDER) {
            edge |= EDGE_EAST;
        }
        if (y <= RESIZE_BORDER) {
            edge |= EDGE_NORTH;
        } else if (y >= height - RESIZE_BORDER) {
            edge |= EDGE_SOUTH;
        }
        return edge;
    }

    private static Cursor resizeCursor(int edge) {
        switch (edge) {
            case EDGE_NORTH:
                return Cursor.getPredefinedCursor(Cursor.N_RESIZE_CURSOR);
            case EDGE_SOUTH:
                return Cursor.getPredefinedCursor(Cursor.S_RESIZE_CURSOR);
            case EDGE_WEST:
                return Cursor.getPredefinedCursor(Cursor.W_RESIZE_CURSOR);
            case EDGE_EAST:
                return Cursor.getPredefinedCursor(Cursor.E_RESIZE_CURSOR);
            case EDGE_NORTH | EDGE_WEST:
                return Cursor.getPredefinedCursor(Cursor.NW_RESIZE_CURSOR);
            case EDGE_NORTH | EDGE_EAST:
                return Cursor.getPredefinedCursor(Cursor.NE_RESIZE_CURSOR);
            case EDGE_SOUTH | EDGE_WEST:
                return Cursor.getPredefinedCursor(Cursor.SW_RESIZE_CURSOR);
            case EDGE_SOUTH | EDGE_EAST:
                return Cursor.getPredefinedCursor(Cursor.SE_RESIZE_CURSOR);
            default:
                return Cursor.getDefaultCursor();
        }
    }

    // ------------------------------------------------------------------
    // 悬浮控件
    // ------------------------------------------------------------------

    /**
     * 悬浮在图片上方的圆形/圆角按钮：半透明底 + 矢量字形，悬停时底色加深
     */
    private static final class OverlayButton extends JComponent {
        private final boolean circular;
        private final Color hoverBackground;
        private final Color pressedBackground;
        private final Color glyphColor;
        private LineIcons.Painter painter;
        private Runnable action;
        private boolean hover;
        private boolean pressed;
        /**
         * 常态底色，为 null 时常态不画底色（标题栏按钮只在悬停时出现底色）
         */
        private Color baseBackground;
        /**
         * 圆形按钮的外圈描边色
         */
        private Color borderColor;
        /**
         * 字形占按钮短边的比例
         */
        private float glyphRatio = 0.42F;

        private OverlayButton(int width, int height, boolean circular,
                              Color hoverBackground, Color pressedBackground,
                              Color glyphColor, LineIcons.Painter painter) {
            this.circular = circular;
            this.hoverBackground = hoverBackground;
            this.pressedBackground = pressedBackground;
            this.glyphColor = glyphColor;
            this.painter = painter;
            setPreferredSize(new Dimension(width, height));
            setCursor(new Cursor(Cursor.HAND_CURSOR));
            addMouseListener(new MouseAdapter() {
                @Override
                public void mouseEntered(MouseEvent e) {
                    hover = true;
                    repaint();
                }

                @Override
                public void mouseExited(MouseEvent e) {
                    hover = false;
                    pressed = false;
                    repaint();
                }

                @Override
                public void mousePressed(MouseEvent e) {
                    if (SwingUtilities.isLeftMouseButton(e) && isEnabled()) {
                        pressed = true;
                        repaint();
                    }
                }

                @Override
                public void mouseReleased(MouseEvent e) {
                    boolean trigger = pressed && SwingUtilities.isLeftMouseButton(e)
                            && contains(e.getPoint()) && isEnabled() && action != null;
                    pressed = false;
                    repaint();
                    if (trigger) {
                        action.run();
                    }
                }
            });
        }

        private void setAction(Runnable action) {
            this.action = action;
        }

        private void setPainter(LineIcons.Painter painter) {
            this.painter = painter;
            repaint();
        }

        private void setBaseBackground(Color baseBackground) {
            this.baseBackground = baseBackground;
            repaint();
        }

        private void setBorderColor(Color borderColor) {
            this.borderColor = borderColor;
            repaint();
        }

        private void setGlyphRatio(float glyphRatio) {
            this.glyphRatio = glyphRatio;
            repaint();
        }

        @Override
        public boolean isOpaque() {
            return false;
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_NORMALIZE);

            if (isEnabled()) {
                Color background = null;
                if (pressed) {
                    background = pressedBackground;
                } else if (hover) {
                    background = hoverBackground;
                } else if (circular) {
                    background = baseBackground;
                }
                if (background != null) {
                    g2.setColor(background);
                    if (circular) {
                        g2.fillOval(0, 0, getWidth() - 1, getHeight() - 1);
                    } else {
                        g2.fillRoundRect(0, 0, getWidth(), getHeight(), 6, 6);
                    }
                }
                if (circular && borderColor != null) {
                    g2.setColor(borderColor);
                    g2.setStroke(new BasicStroke(1.0F));
                    g2.drawOval(0, 0, getWidth() - 1, getHeight() - 1);
                }
            }

            float alpha = isEnabled() ? 1.0F : 0.35F;
            Color color = new Color(glyphColor.getRed(), glyphColor.getGreen(),
                    glyphColor.getBlue(), Math.round(255 * alpha));

            // 字形按 20×20 画布设计，等比缩放后线宽恒为 1.6px
            double glyphScale = Math.min(getWidth(), getHeight()) * glyphRatio / 20.0;
            g2.translate((getWidth() - 20 * glyphScale) / 2.0, (getHeight() - 20 * glyphScale) / 2.0);
            g2.scale(glyphScale, glyphScale);
            g2.setStroke(new BasicStroke(1.6F / (float) glyphScale,
                    BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            painter.paint(g2, color);
            g2.dispose();
        }
    }

    /**
     * 页码胶囊：半透明圆角底 + 居中白色文字
     */
    private static final class CounterPill extends JComponent {
        private String text = "";

        private CounterPill() {
            setOpaque(false);
        }

        private void setText(String text) {
            if (!text.equals(this.text)) {
                this.text = text;
                repaint();
            }
        }

        @Override
        public boolean isOpaque() {
            return false;
        }

        @Override
        protected void paintComponent(Graphics g) {
            if (text == null || text.isEmpty()) {
                return;
            }
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            // 自绘文字必须带上系统字体渲染提示，避免文字发虚
            Toolkit toolkit = Toolkit.getDefaultToolkit();
            Object desktopHints = toolkit.getDesktopProperty("awt.font.desktophints");
            if (desktopHints instanceof RenderingHints hints) {
                g2.addRenderingHints(hints);
            }
            g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
            g2.setFont(FontUtil.getDefaultFont(13));
            FontMetrics metrics = g2.getFontMetrics();

            int pillWidth = metrics.stringWidth(text) + 24;
            int pillHeight = 24;
            int x = (getWidth() - pillWidth) / 2;
            int y = (getHeight() - pillHeight) / 2;

            g2.setColor(COUNTER_BACKGROUND);
            g2.fillRoundRect(x, y, pillWidth, pillHeight, pillHeight, pillHeight);
            g2.setColor(COUNTER_TEXT);
            int textX = x + 12;
            int textY = y + (pillHeight - metrics.getHeight()) / 2 + metrics.getAscent();
            g2.drawString(text, textX, textY);
            g2.dispose();
        }
    }

    // ------------------------------------------------------------------
    // 矢量字形（坐标基于 20×20 画布）
    // ------------------------------------------------------------------

    private static void paintChevronLeft(Graphics2D g2, Color color) {
        g2.setColor(color);
        // 与微信一致的大号细线箭头，画布内尽量舒展
        g2.drawLine(14, 4, 7, 10);
        g2.drawLine(7, 10, 14, 16);
    }

    private static void paintChevronRight(Graphics2D g2, Color color) {
        g2.setColor(color);
        g2.drawLine(6, 4, 13, 10);
        g2.drawLine(13, 10, 6, 16);
    }

    /**
     * 顺时针旋转：环形箭头，缺口留在右上，箭头落在圆环顶部并指向顺时针方向
     */
    private static void paintRotateGlyph(Graphics2D g2, Color color) {
        g2.setColor(color);
        final double center = 10.0;
        final double radius = 5.8;
        g2.draw(new Arc2D.Double(center - radius, center - radius, radius * 2, radius * 2,
                50, -320, Arc2D.OPEN));
        // 顶部的箭头头部，两条边沿切线反向张开
        double tipX = center;
        double tipY = center - radius;
        for (double offset : new double[]{-0.55, 0.55}) {
            double angle = Math.PI + offset;
            g2.draw(new Line2D.Double(tipX, tipY,
                    tipX + Math.cos(angle) * 3.4, tipY + Math.sin(angle) * 3.4));
        }
    }

    private static void paintMinGlyph(Graphics2D g2, Color color) {
        g2.setColor(color);
        g2.drawLine(5, 10, 15, 10);
    }

    private static void paintMaxGlyph(Graphics2D g2, Color color) {
        g2.setColor(color);
        g2.drawRect(5, 5, 10, 10);
    }

    private static void paintRestoreGlyph(Graphics2D g2, Color color) {
        g2.setColor(color);
        g2.drawRect(5, 7, 9, 9);
        g2.drawLine(7, 7, 7, 5);
        g2.drawLine(7, 5, 15, 5);
        g2.drawLine(15, 5, 15, 13);
        g2.drawLine(15, 13, 13, 13);
    }

    private static void paintCloseGlyph(Graphics2D g2, Color color) {
        g2.setColor(color);
        g2.drawLine(6, 6, 14, 14);
        g2.drawLine(14, 6, 6, 14);
    }
}