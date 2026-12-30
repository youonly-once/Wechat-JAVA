package cn.shu.wechat.swing.frames;


import cn.shu.wechat.api.WeChatTool;
import cn.shu.wechat.core.Core;
import cn.shu.wechat.swing.components.Colors;
import cn.shu.wechat.swing.media.SoundPlayer;
import cn.shu.wechat.swing.panels.RightPanel;
import cn.shu.wechat.swing.panels.left.LeftPanel;
import cn.shu.wechat.swing.panels.left.TabOperationPanel;
import cn.shu.wechat.swing.theme.ThemeManager;
import cn.shu.wechat.utils.*;
import lombok.Getter;
import lombok.extern.log4j.Log4j2;

import javax.swing.*;
import javax.swing.border.CompoundBorder;
import javax.swing.border.EmptyBorder;
import javax.swing.border.MatteBorder;
import java.awt.*;
import java.awt.event.*;
import java.util.concurrent.locks.LockSupport;

/**
 * Created by 舒新胜 on 17-5-28.
 */
@Log4j2
@Getter
public class MainFrame extends JFrame {
    public final static int DEFAULT_WIDTH = 900+200;
    public static int DEFAULT_HEIGHT = 650;
    public final static int MIN_DEFAULT_WIDTH = 900+200;
    public final static int MIN_DEFAULT_HEIGHT = 650;
    public final static int LEFT_PANEL_WIDTH = 250+100;
    /**
     * 无边框窗口四周用于拖拽缩放的留白
     */
    private static final int RESIZE_BORDER = 4;
    public int currentWindowWidth = DEFAULT_WIDTH;
    public int currentWindowHeight = DEFAULT_HEIGHT;
    private static final long NOTIFY_INTERVAL_MS = 10_000; // 提示最小间隔：10秒
    private static volatile long lastNotifyTime = 0;
    /**
     * 主窗口左面板
     */
    private LeftPanel leftPanel;

    /**
     * 窗口最左侧导航栏（头像、聊天、联系人及菜单）
     */
    private TabOperationPanel sideBarPanel;

    /**
     * 是否锁屏
     */
    private boolean isLock;
    /**
     * 右面版
     */
    private RightPanel rightPanel;

    /**
     * 左侧会话列表与右侧内容区的容器
     */
    private JPanel contentPanel;

    private LockFrame lockFrame;
    /**
     * 边缘缩放处理器
     */
    private final RootResizeHandler resizeHandler = new RootResizeHandler();
    /**
     * 无边框窗口的根容器，四周留白用于拖拽缩放
     */
    private JPanel rootPanel;
    /**
     * 自定义窗口标题栏
     */
    private WindowTitleBar titleBar;


    @Getter
    private static MainFrame context;

    /**
     * 正常时的任务栏图标
     */
    private Image normalTrayIcon;

    /**
     * 闪动时的任务栏图标
     */
    private Image emptyTrayIcon;

    /**
     * 任务栏图例
     */
    private TrayIcon trayIcon;

    /**
     * 任务栏图标是否闪动
     */
    private volatile boolean trayFlashing = false;

    /**
     * 任务栏图标闪烁线程
     */
    private Thread trayFlashingThread;


    public MainFrame() {
        super("微信-舒专用版");
        context = this;
        initComponents();
        initView();
        try {
            initTray();
        } catch (AWTException e) {
            throw new RuntimeException(e);
        }
        initTrayFlashingThread();
        // 后台预热高频图标缓存，避免首次渲染消息组件时在 EDT 上同步解码
        IconUtil.preloadCommonIcons();
    }



    /**
     * 初始化系统托盘图标
     */
    private void initTray() throws AWTException {
        SystemTray systemTray = SystemTray.getSystemTray();

        if (OSUtil.getOsType() == OSUtil.Mac_OS) {
            normalTrayIcon = IconUtil.getBufferedImage(this, "/image/ic_launcher_dark.png", 40, 40);
        } else {
            normalTrayIcon = IconUtil.getBufferedImage(this, "/image/ic_launcher.png", 40, 40);
        }

        emptyTrayIcon = IconUtil.getBufferedImage(this, "/image/ic_launcher_empty.png", 40, 40);

        trayIcon = new TrayIcon(normalTrayIcon, Core.getNickName());
        trayIcon.setImageAutoSize(true);
        trayIcon.addMouseListener(new MouseAdapter() {

            @Override
            public void mousePressed(MouseEvent e) {
                // 右键显示 Swing 菜单
                if (e.getButton() == MouseEvent.BUTTON3) {
                    showTrayPopupMenu(
                            e.getXOnScreen(),
                            e.getYOnScreen()
                    );
                    return;
                }
                if (e.getButton() == MouseEvent.BUTTON1) {



                // 显示主窗口
                if (isLock){
                   lock();
                }else{
                    setVisible(true);
                    setState(0);
                    // 任务栏图标停止闪动
                    if (trayFlashing) {
                        trayFlashing = false;
                        trayIcon.setImage(normalTrayIcon);
                    }
                }


                super.mouseClicked(e);
                }
            }
        });

//        JPopupMenu menu = new JPopupMenu();
//
//        JMenuItem  exitItem = new JMenuItem ("退出");
//        exitItem.addActionListener(new ActionListener() {
//            @Override
//            public void actionPerformed(ActionEvent e) {
//               // WeChatTool.webWXLogOut();
//                System.exit(0);
//            }
//        });
//
//        JMenuItem  exitMandatoryItem = new JMenuItem ("强制退出");
//        exitMandatoryItem.addActionListener(new ActionListener() {
//            @Override
//            public void actionPerformed(ActionEvent e) {
//                // WeChatTool.webWXLogOut();
//                System.exit(1);
//            }
//        });
//
//        JMenuItem  reLogin = new JMenuItem ("重新登录");
//        reLogin.addActionListener(new ActionListener() {
//            @Override
//            public void actionPerformed(ActionEvent e) {
//                WeChatTool.webWXLogOut();
//                System.exit(1);
//            }
//        });
//
//        JMenuItem  showItem = new JMenuItem ("打开微信");
//        showItem.addActionListener(
//                e -> {
//                    if (isLock)lock();
//                    else unLock();
//                });
//        JMenuItem  lockItem = new JMenuItem ("锁屏");
//        lockItem.addActionListener(
//                e -> lock());
//
//        menu.add(showItem);
//        menu.add(lockItem);
//        menu.add(reLogin);
//        menu.add(exitMandatoryItem);
//        menu.add(exitItem);
//
//        // 监听托盘图标鼠标事件
//        trayIcon.setPopupMenu(menu);
        systemTray.add(trayIcon);

    }
    private void showTrayPopupMenu(int x, int y) {
        SwingUtilities.invokeLater(() -> {

            JWindow window = new JWindow();
            JPanel anchor = new JPanel();



            JPopupMenu menu = new JPopupMenu();

            Font font = FontUtil.getDefaultFont();

            menu.setFont(font);

            JMenuItem showItem = new JMenuItem("打开微信");
            JMenuItem lockItem = new JMenuItem("锁屏");
            JMenuItem exitItem = new JMenuItem("退出");
            JMenuItem exitMandatoryItem = new JMenuItem("强制退出");
            JMenuItem reLogin = new JMenuItem("重新登录");

            JMenuItem[] items = {
                    showItem,
                    lockItem,
                    reLogin,
                    exitMandatoryItem,
                    exitItem
            };

            for (JMenuItem item : items) {
                item.setFont(font);
                menu.add(item);
            }

            showItem.addActionListener(e -> {
                if (isLock) {
                    lock();
                } else {
                    setVisible(true);
                    setState(JFrame.NORMAL);
                }
            });

            lockItem.addActionListener(e -> lock());

            exitItem.addActionListener(e -> System.exit(0));

            exitMandatoryItem.addActionListener(e -> System.exit(1));

            reLogin.addActionListener(e -> {
                WeChatTool.webWXLogOut();
                System.exit(1);
            });
            window.setContentPane(anchor);

            window.setContentPane(anchor);
            window.setSize(1, 1);
            window.setLocation(x, y - menu.getPreferredSize().height);

// 防止重复释放
            final boolean[] disposed = {false};

// 统一关闭窗口
            Runnable closeWindow = () -> {
                if (!disposed[0]) {
                    disposed[0] = true;
                    window.dispose();
                }
            };

// 全局监听鼠标点击和移动
            AWTEventListener mouseListener = event -> {

                if (!(event instanceof MouseEvent)) {
                    return;
                }

                MouseEvent mouseEvent = (MouseEvent) event;

                int id = mouseEvent.getID();

                // 只处理鼠标按下和移动
                if (id != MouseEvent.MOUSE_PRESSED
                        && id != MouseEvent.MOUSE_MOVED) {
                    return;
                }

                if (!menu.isVisible()) {
                    return;
                }

                Point point = mouseEvent.getLocationOnScreen();

                // 获取菜单真实屏幕坐标
                Point menuLocation = menu.getLocationOnScreen();

                Rectangle menuBounds = new Rectangle(
                        menuLocation.x,
                        menuLocation.y,
                        menu.getWidth(),
                        menu.getHeight()
                );

                // 菜单外点击或鼠标移动到菜单外
                if (!menuBounds.contains(point)) {
                    menu.setVisible(false);
                }
            };

// 注册全局鼠标监听
            Toolkit.getDefaultToolkit().addAWTEventListener(
                    mouseListener,
                    AWTEvent.MOUSE_EVENT_MASK
                            | AWTEvent.MOUSE_MOTION_EVENT_MASK
            );

// 菜单关闭后清理监听
            menu.addPopupMenuListener(
                    new javax.swing.event.PopupMenuListener() {

                        @Override
                        public void popupMenuWillBecomeVisible(
                                javax.swing.event.PopupMenuEvent e) {
                        }

                        @Override
                        public void popupMenuWillBecomeInvisible(
                                javax.swing.event.PopupMenuEvent e) {
                            Toolkit.getDefaultToolkit()
                                    .removeAWTEventListener(mouseListener);
                            closeWindow.run();
                        }

                        @Override
                        public void popupMenuCanceled(
                                javax.swing.event.PopupMenuEvent e) {
                            Toolkit.getDefaultToolkit()
                                    .removeAWTEventListener(mouseListener);
                            closeWindow.run();
                        }
                    }
            );

            window.setVisible(true);
            menu.show(anchor, 0, 0);

        });
    }
    /**
     * 显示通知
     *
     * @param caption     说明文字
     * @param text        提醒消息
     * @param messageType 消息类型
     */
    private void displayMessage(String caption, String text, TrayIcon.MessageType messageType) {
        trayIcon.displayMessage(caption, text, messageType);
    }

    /**
     * 清除剪切板缓存文件
     */
    private void clearClipboardCache() {
        ClipboardUtil.clearCache();
    }


    /**
     * 初始化任务栏图标闪烁 线程
     */
    private void initTrayFlashingThread() {
        ExecutorServiceUtil.getGlobalExecutorService().submit(() -> {
            trayFlashingThread = Thread.currentThread();
            trayFlashingThread.setName("TrayFlashingThread");
            while (true) {
                try {
                    if (!trayFlashing) {
                        LockSupport.park();
                        // 线程被唤醒后继续循环
                        continue;
                    }
                    // 在 EDT 安全更新托盘图标为“空”
                    SwingUtilities.invokeLater(() -> trayIcon.setImage(emptyTrayIcon));
                    SleepUtils.sleep(500);

                    // 在 EDT 安全更新托盘图标为“正常”
                    SwingUtilities.invokeLater(() -> trayIcon.setImage(normalTrayIcon));
                    SleepUtils.sleep(500);
                }catch (Exception e){
                    log.error(e.getMessage(),e);
                }
            }
        });
    }
    /**
     * 设置任务栏图标闪动
     */
    public void setTrayFlashing(boolean flashing) {
        setTrayFlashing(flashing,"新消息","您有一条新消息，请查收");
    }
    /**
     * 设置任务栏图标闪动
     */
    public void setTrayFlashing(boolean flashing,String title,String msg) {
        if (flashing) {
            SoundPlayer.playMessageSound();
        }
        SwingUtilities.invokeLater(() -> {
            trayFlashing = flashing;

            if (trayFlashing) {
                //唤醒线程 闪烁
                if (trayFlashingThread != null) {
                    LockSupport.unpark(trayFlashingThread);
                }


                if (SystemTray.isSupported()) {
                    long now = System.currentTimeMillis();
                    if (now - lastNotifyTime >= NOTIFY_INTERVAL_MS) {
                        trayIcon.displayMessage(title, msg, TrayIcon.MessageType.INFO);
                        lastNotifyTime = now;
                    }
                }


            }
        });
    }

    private void initComponents() {
        // 去掉系统标题栏，改用应用内自绘标题栏
        setUndecorated(true);
        setDefaultCloseOperation(JFrame.HIDE_ON_CLOSE);

        // 任务栏图标
        if (OSUtil.getOsType() != OSUtil.Mac_OS) {
            setIconImage(IconUtil.getBufferedImage(this, "/image/ic_launcher.png", 40, 40));
        }

        UIManager.put("Label.font", FontUtil.getDefaultFont());
        UIManager.put("Panel.font", FontUtil.getDefaultFont());
        UIManager.put("TextArea.font", FontUtil.getDefaultFont());

        UIManager.put("Panel.background", Colors.WINDOW_BACKGROUND);
        UIManager.put("CheckBox.background", Colors.WINDOW_BACKGROUND);


        leftPanel = new LeftPanel();
        leftPanel.setPreferredSize(new Dimension(LEFT_PANEL_WIDTH, currentWindowHeight));
        sideBarPanel = new TabOperationPanel(leftPanel);
        sideBarPanel.setPreferredSize(new Dimension(TabOperationPanel.WIDTH, currentWindowHeight));
        rightPanel = new RightPanel();
    }

    private void initView() {
        GraphicsConfiguration gc = GraphicsEnvironment
                .getLocalGraphicsEnvironment()
                .getDefaultScreenDevice()
                .getDefaultConfiguration();
        Rectangle bounds = gc.getBounds();
        Insets insets = Toolkit.getDefaultToolkit().getScreenInsets(gc);

        int usableHeight = bounds.height - insets.top - insets.bottom;
        DEFAULT_HEIGHT = usableHeight*4/5;
        System.out.println("可用桌面高度: " + usableHeight);


        setSize(DEFAULT_WIDTH, DEFAULT_HEIGHT);
        setMinimumSize(new Dimension(MIN_DEFAULT_WIDTH, MIN_DEFAULT_HEIGHT));
        setResizable(true);

        if (OSUtil.getOsType() != OSUtil.Mac_OS) {
            // 隐藏标题栏
            //setUndecorated(true);

            String windows = "com.sun.java.swing.plaf.windows.WindowsLookAndFeel";
            try {
                UIManager.setLookAndFeel(windows);
            } catch (Exception e) {
                log.error(e.getMessage(),e);
            }
        }

        // 主题默认配色需要在 LookAndFeel 安装之后写入，之后创建的组件才能跟随主题
        ThemeManager.installUiDefaults();

        setListeners();

        // 侧边导航栏固定在最左侧，左侧面板与右侧内容区共同填充剩余空间
        contentPanel = new JPanel(new BorderLayout());
        contentPanel.add(leftPanel, BorderLayout.WEST);
        contentPanel.add(rightPanel, BorderLayout.CENTER);

        JPanel bodyPanel = new JPanel(new BorderLayout());
        bodyPanel.add(sideBarPanel, BorderLayout.WEST);
        bodyPanel.add(contentPanel, BorderLayout.CENTER);

        titleBar = new WindowTitleBar(this);

        // 1px 描边内部留出缩放热区，避免无边框窗口无法拖拽改变大小
        rootPanel = new JPanel(new BorderLayout());
        rootPanel.setBackground(Colors.WINDOW_BACKGROUND_LIGHT);
        rootPanel.setBorder(new CompoundBorder(
                new MatteBorder(1, 1, 1, 1, Colors.DIALOG_BORDER),
                new EmptyBorder(RESIZE_BORDER - 1, RESIZE_BORDER - 1, RESIZE_BORDER - 1, RESIZE_BORDER - 1)));
        rootPanel.add(titleBar, BorderLayout.NORTH);
        rootPanel.add(bodyPanel, BorderLayout.CENTER);
        rootPanel.addMouseListener(resizeHandler);
        rootPanel.addMouseMotionListener(resizeHandler);

        setContentPane(rootPanel);
        setLocationRelativeTo(null);
    }

    /**
     * 显示或隐藏左侧会话列表。
     * 定时任务等全宽页面隐藏列表后，右侧内容区会占满剩余空间。
     */
    public void setLeftPanelVisible(boolean visible) {
        if (leftPanel.isVisible() == visible) {
            return;
        }
        leftPanel.setVisible(visible);
        contentPanel.revalidate();
        contentPanel.repaint();
    }


    private void setListeners() {
        addComponentListener(new ComponentAdapter() {
            @Override
            public void componentResized(ComponentEvent e) {
                currentWindowWidth = (int) e.getComponent().getBounds().getWidth();
                currentWindowHeight = (int) e.getComponent().getBounds().getHeight();
            }
        });
    }

    @Override
    public void dispose() {

        // 移除托盘图标
        SystemTray.getSystemTray().remove(trayIcon);
        super.dispose();
        WeChatTool.webWXLogOut();
    }


    public void lock(){
        this.isLock = true;

        if (lockFrame == null){
            lockFrame = new LockFrame();
        }
        lockFrame.setVisible(true);
        this.setVisible(false);



    }

    public void unLock(){
        this.isLock = false;

        this.setVisible(true);
        if (lockFrame != null){
            lockFrame.dispose();
            lockFrame =null;
        }
    }

    /**
     * 无边框窗口的边缘拖拽缩放。
     * 只在 rootPanel 自身的留白区域触发，子组件上的事件不会被拦截。
     */
    private class RootResizeHandler extends MouseAdapter {

        private static final int NONE = 0;
        private static final int NORTH = 1;
        private static final int SOUTH = 2;
        private static final int WEST = 4;
        private static final int EAST = 8;

        private int currentEdge = NONE;
        private Point startPoint;
        private Rectangle startBounds;

        @Override
        public void mouseMoved(MouseEvent e) {
            rootPanel.setCursor(cursorFor(edgeAt(e)));
        }

        @Override
        public void mousePressed(MouseEvent e) {
            currentEdge = edgeAt(e);
            if (currentEdge == NONE) {
                return;
            }
            startPoint = e.getLocationOnScreen();
            startBounds = MainFrame.this.getBounds();
        }

        @Override
        public void mouseDragged(MouseEvent e) {
            if (currentEdge == NONE || startPoint == null) {
                return;
            }
            Point current = e.getLocationOnScreen();
            int dx = current.x - startPoint.x;
            int dy = current.y - startPoint.y;

            Rectangle bounds = new Rectangle(startBounds);
            if ((currentEdge & WEST) != 0) {
                bounds.x += dx;
                bounds.width -= dx;
            }
            if ((currentEdge & EAST) != 0) {
                bounds.width += dx;
            }
            if ((currentEdge & NORTH) != 0) {
                bounds.y += dy;
                bounds.height -= dy;
            }
            if ((currentEdge & SOUTH) != 0) {
                bounds.height += dy;
            }

            // 左侧/顶部拖拽时保持右下角固定，限制最小尺寸后需要回退位置
            if (bounds.width < MIN_DEFAULT_WIDTH) {
                if ((currentEdge & WEST) != 0) {
                    bounds.x = startBounds.x + startBounds.width - MIN_DEFAULT_WIDTH;
                }
                bounds.width = MIN_DEFAULT_WIDTH;
            }
            if (bounds.height < MIN_DEFAULT_HEIGHT) {
                if ((currentEdge & NORTH) != 0) {
                    bounds.y = startBounds.y + startBounds.height - MIN_DEFAULT_HEIGHT;
                }
                bounds.height = MIN_DEFAULT_HEIGHT;
            }
            MainFrame.this.setBounds(bounds);
        }

        @Override
        public void mouseReleased(MouseEvent e) {
            currentEdge = NONE;
            startPoint = null;
        }

        private int edgeAt(MouseEvent e) {
            int edge = NONE;
            int width = rootPanel.getWidth();
            int height = rootPanel.getHeight();
            if (e.getY() <= RESIZE_BORDER) {
                edge |= NORTH;
            }
            if (e.getY() >= height - RESIZE_BORDER - 1) {
                edge |= SOUTH;
            }
            if (e.getX() <= RESIZE_BORDER) {
                edge |= WEST;
            }
            if (e.getX() >= width - RESIZE_BORDER - 1) {
                edge |= EAST;
            }
            return edge;
        }

        private Cursor cursorFor(int edge) {
            return switch (edge) {
                case NORTH -> Cursor.getPredefinedCursor(Cursor.N_RESIZE_CURSOR);
                case SOUTH -> Cursor.getPredefinedCursor(Cursor.S_RESIZE_CURSOR);
                case WEST -> Cursor.getPredefinedCursor(Cursor.W_RESIZE_CURSOR);
                case EAST -> Cursor.getPredefinedCursor(Cursor.E_RESIZE_CURSOR);
                case NORTH | WEST -> Cursor.getPredefinedCursor(Cursor.NW_RESIZE_CURSOR);
                case NORTH | EAST -> Cursor.getPredefinedCursor(Cursor.NE_RESIZE_CURSOR);
                case SOUTH | WEST -> Cursor.getPredefinedCursor(Cursor.SW_RESIZE_CURSOR);
                case SOUTH | EAST -> Cursor.getPredefinedCursor(Cursor.SE_RESIZE_CURSOR);
                default -> Cursor.getDefaultCursor();
            };
        }
    }
}

