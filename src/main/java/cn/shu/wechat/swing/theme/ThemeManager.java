package cn.shu.wechat.swing.theme;

import cn.shu.wechat.configuration.WechatConfiguration;
import cn.shu.wechat.swing.components.FallbackLabelUI;

import javax.swing.*;
import java.awt.*;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.List;
import java.util.Properties;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Consumer;

/**
 * 主题管理器。
 * 负责当前主题的读取/持久化、界面默认配色安装以及主题切换后的整体重绘。
 * 界面取色统一走 {@code Colors}，其底层是动态颜色，因此切换主题不需要重建任何窗口。
 *
 * @author 舒新胜
 */
public final class ThemeManager {

    private static final String CONFIG_FILE_NAME = "ui.properties";

    private static final String KEY_THEME = "theme";
    private static final List<Consumer<Theme>> LISTENERS = new CopyOnWriteArrayList<>();
    /**
     * 当前主题，默认浅色
     */
    private static volatile Theme current = Theme.LIGHT;

    private ThemeManager() {
    }

    public static Theme getTheme() {
        return current;
    }

    /**
     * 切换主题：更新当前主题、持久化、刷新界面默认配色并重绘所有窗口
     */
    public static void setTheme(Theme theme) {
        if (theme == null || theme == current) {
            return;
        }
        current = theme;
        save();
        runOnEdt(() -> {
            installUiDefaults();
            repaintAllWindows();
            for (Consumer<Theme> listener : LISTENERS) {
                try {
                    listener.accept(theme);
                } catch (RuntimeException ignored) {
                    // 单个监听器异常不影响其他界面刷新
                }
            }
        });
    }

    public static boolean isDark() {
        return current == Theme.DARK;
    }

    /**
     * 查询槽位颜色
     */
    public static Color color(ThemeToken token) {
        return current.color(token);
    }

    /**
     * 注册主题切换监听，回调在 EDT 上执行
     */
    public static void addListener(Consumer<Theme> listener) {
        LISTENERS.add(listener);
    }

    public static void removeListener(Consumer<Theme> listener) {
        LISTENERS.remove(listener);
    }

    /**
     * 从配置文件读取上次选择的主题，损坏或缺失时回退浅色
     */
    public static void load() {
        Path file = configFile();
        if (file == null || !Files.exists(file)) {
            return;
        }
        Properties properties = new Properties();
        try (InputStream in = Files.newInputStream(file)) {
            properties.load(in);
        } catch (IOException e) {
            return;
        }
        current = parse(properties.getProperty(KEY_THEME));
    }

    /**
     * 在浅色/深色之间切换
     */
    public static void toggle() {
        setTheme(isDark() ? Theme.LIGHT : Theme.DARK);
    }

    /**
     * 安装界面默认配色。
     * 这些默认值使用动态颜色，之后新建的组件即使不显式设置颜色也能跟随主题。
     */
    public static void installUiDefaults() {
        // 标签支持字形回退：微软雅黑缺 emoji/特殊符号字形时改用 Segoe UI Symbol 绘制，避免显示成方框
        UIManager.put("LabelUI", FallbackLabelUI.class.getName());
        put("Panel.background", ThemeToken.WINDOW_BACKGROUND);
        put("Panel.foreground", ThemeToken.TEXT_PRIMARY);
        put("Label.foreground", ThemeToken.TEXT_PRIMARY);
        put("Label.disabledForeground", ThemeToken.TEXT_SECONDARY);
        put("CheckBox.background", ThemeToken.WINDOW_BACKGROUND);
        put("CheckBox.foreground", ThemeToken.TEXT_PRIMARY);
        put("RadioButton.background", ThemeToken.WINDOW_BACKGROUND);
        put("RadioButton.foreground", ThemeToken.TEXT_PRIMARY);
        put("TextField.background", ThemeToken.CARD_BACKGROUND);
        put("TextField.foreground", ThemeToken.TEXT_PRIMARY);
        put("TextField.caretForeground", ThemeToken.TEXT_PRIMARY);
        put("TextField.selectionBackground", ThemeToken.SIDE_BAR_ITEM_ACTIVE);
        put("TextArea.background", ThemeToken.CARD_BACKGROUND);
        put("TextArea.foreground", ThemeToken.TEXT_PRIMARY);
        put("TextPane.background", ThemeToken.CARD_BACKGROUND);
        put("TextPane.foreground", ThemeToken.TEXT_PRIMARY);
        put("PasswordField.background", ThemeToken.CARD_BACKGROUND);
        put("PasswordField.foreground", ThemeToken.TEXT_PRIMARY);
        put("ComboBox.background", ThemeToken.CARD_BACKGROUND);
        put("ComboBox.foreground", ThemeToken.TEXT_PRIMARY);
        put("Button.background", ThemeToken.LIGHT_GRAY);
        put("Button.foreground", ThemeToken.TEXT_PRIMARY);
        put("ScrollPane.background", ThemeToken.WINDOW_BACKGROUND);
        put("Viewport.background", ThemeToken.WINDOW_BACKGROUND);
        put("List.background", ThemeToken.CARD_BACKGROUND);
        put("List.foreground", ThemeToken.TEXT_PRIMARY);
        put("Table.background", ThemeToken.CARD_BACKGROUND);
        put("Table.foreground", ThemeToken.TEXT_PRIMARY);
        put("Table.gridColor", ThemeToken.LIGHT_GRAY);
        put("TableHeader.background", ThemeToken.WINDOW_BACKGROUND);
        put("TableHeader.foreground", ThemeToken.TEXT_PRIMARY);
        put("ToolTip.background", ThemeToken.CARD_BACKGROUND);
        put("ToolTip.foreground", ThemeToken.TEXT_PRIMARY);
        put("OptionPane.background", ThemeToken.WINDOW_BACKGROUND);
        put("OptionPane.messageForeground", ThemeToken.TEXT_PRIMARY);
        // 弹出菜单：Windows 外观的菜单背景取自 UIManager，必须一并替换成主题色
        put("PopupMenu.background", ThemeToken.CARD_BACKGROUND);
        put("PopupMenu.foreground", ThemeToken.TEXT_PRIMARY);
        put("MenuItem.background", ThemeToken.CARD_BACKGROUND);
        put("MenuItem.foreground", ThemeToken.TEXT_PRIMARY);
        put("MenuItem.selectionBackground", ThemeToken.SIDE_BAR_ITEM_ACTIVE);
        put("MenuItem.selectionForeground", ThemeToken.TEXT_PRIMARY);
        put("Menu.background", ThemeToken.CARD_BACKGROUND);
        put("Menu.foreground", ThemeToken.TEXT_PRIMARY);
        put("Menu.selectionBackground", ThemeToken.SIDE_BAR_ITEM_ACTIVE);
        put("Menu.selectionForeground", ThemeToken.TEXT_PRIMARY);
        put("MenuBar.background", ThemeToken.CARD_BACKGROUND);
        put("MenuBar.foreground", ThemeToken.TEXT_PRIMARY);
    }

    private static void put(String key, ThemeToken token) {
        UIManager.put(key, ThemeColor.of(token));
    }

    /**
     * 重绘所有已显示窗口，使动态颜色立即生效
     */
    public static void repaintAllWindows() {
        for (Window window : Window.getWindows()) {
            if (window == null || !window.isDisplayable()) {
                continue;
            }
            repaintTree(window);
            window.repaint();
        }
    }

    private static void repaintTree(Component component) {
        component.repaint();
        if (component instanceof Container container) {
            for (Component child : container.getComponents()) {
                repaintTree(child);
            }
        }
    }

    private static void runOnEdt(Runnable runnable) {
        if (SwingUtilities.isEventDispatchThread()) {
            runnable.run();
        } else {
            SwingUtilities.invokeLater(runnable);
        }
    }

    private static Theme parse(String value) {
        if (value != null && "dark".equalsIgnoreCase(value.trim())) {
            return Theme.DARK;
        }
        return Theme.LIGHT;
    }

    private static void save() {
        Path file = configFile();
        if (file == null) {
            return;
        }
        Properties properties = new Properties();
        properties.setProperty(KEY_THEME, isDark() ? "dark" : "light");
        try {
            if (file.getParent() != null) {
                Files.createDirectories(file.getParent());
            }
            try (OutputStream out = Files.newOutputStream(file)) {
                properties.store(out, "AutoWeChat UI settings");
            }
        } catch (IOException ignored) {
            // 配置写入失败不影响本次主题切换
        }
    }

    /**
     * 配置保存在应用数据目录，取不到时退回用户主目录
     */
    private static Path configFile() {
        try {
            WechatConfiguration configuration = WechatConfiguration.getInstance();
            if (configuration != null && configuration.getBasePath() != null) {
                return Paths.get(configuration.getBasePath(), CONFIG_FILE_NAME);
            }
        } catch (Throwable ignored) {
            // 非 Spring 环境（如预览工具）下直接使用用户目录
        }
        String home = System.getProperty("user.home");
        if (home == null) {
            return null;
        }
        return Paths.get(home, ".autowechat", CONFIG_FILE_NAME);
    }
}