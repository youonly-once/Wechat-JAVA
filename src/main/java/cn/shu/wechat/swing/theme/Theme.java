package cn.shu.wechat.swing.theme;

import java.awt.*;
import java.util.EnumMap;
import java.util.Map;

/**
 * 主题定义。
 * 每个主题维护一份 {@link ThemeToken} 到颜色值的映射，界面通过 {@code Colors} 取色时实时读取，
 * 因此切换主题只需要替换当前主题并重绘。
 *
 * @author 舒新胜
 */
public enum Theme {

    /**
     * 浅色主题：左侧导航偏灰、会话列表近白、内容区纯白
     */
    LIGHT("浅色", palette(
            ThemeToken.RED, rgb(245, 74, 74),
            ThemeToken.FONT_BLACK, rgb(24, 24, 24),
            ThemeToken.SHADOW, rgb(221, 221, 221),
            ThemeToken.GROUP_AVATAR_BACKGROUND, rgb(221, 221, 221),
            ThemeToken.SCROLL_BAR_THUMB, rgb(170, 170, 170),
            ThemeToken.WINDOW_BACKGROUND_LIGHT, rgb(250, 250, 250),
            ThemeToken.BG_GRAY, rgb(234, 232, 231),
            ThemeToken.SIDE_BAR_BACKGROUND, rgb(236, 236, 236),
            ThemeToken.FONT_WHITE, rgb(255, 255, 255),
            ThemeToken.CHAT_BACKGROUND_WHITE, rgb(255, 255, 255),
            ThemeToken.SIDE_BAR_ITEM_ACTIVE, rgb(218, 218, 218),
            ThemeToken.SIDE_BAR_ITEM_HOVER, rgb(228, 228, 228),
            ThemeToken.SIDE_BAR_DIVIDER, rgb(212, 212, 212),
            ThemeToken.DARKER, rgb(38, 41, 46),
            ThemeToken.WINDOW_BACKGROUND, rgb(245, 245, 245),
            ThemeToken.CARD_BACKGROUND, rgb(255, 255, 255),
            ThemeToken.BADGE_BACKGROUND, rgb(245, 74, 74),
            ThemeToken.TEXT_PRIMARY, rgb(30, 30, 30),
            ThemeToken.TEXT_SECONDARY, rgb(138, 138, 138),
            ThemeToken.DARK, rgb(32, 33, 36),
            ThemeToken.SCROLL_BAR_TRACK_LIGHT, rgb(232, 232, 232),
            ThemeToken.PROGRESS_BAR_START, rgb(178, 226, 129),
            ThemeToken.PROGRESS_BAR_END, rgb(133, 194, 97),
            ThemeToken.FONT_GRAY, rgb(150, 150, 150),
            ThemeToken.FONT_GRAY_DARKER, rgb(150, 150, 150),
            ThemeToken.LEFT_WINDOW_BACKGROUND, rgb(247, 247, 247),
            ThemeToken.ITEM_SELECTED_DARK, rgb(226, 226, 226),
            ThemeToken.ITEM_SELECTED, rgb(226, 226, 226),
            ThemeToken.ITEM_SELECTED_LIGHT, rgb(237, 237, 237),
            ThemeToken.LIGHT_GRAY, rgb(233, 233, 233),
            ThemeToken.DIALOG_BORDER, rgb(220, 220, 220),
            ThemeToken.MAIN_COLOR, rgb(7, 193, 96),
            ThemeToken.MAIN_COLOR_DARKER, rgb(6, 173, 86),
            ThemeToken.MESSAGE_SENT_TEXT, rgb(24, 24, 24)
    )),

    /**
     * 深色主题：整体偏暗，品牌绿与未读红保持醒目
     */
    DARK("深色", palette(
            ThemeToken.RED, rgb(235, 90, 90),
            ThemeToken.FONT_BLACK, rgb(230, 230, 230),
            ThemeToken.SHADOW, rgb(56, 56, 56),
            ThemeToken.GROUP_AVATAR_BACKGROUND, rgb(58, 58, 58),
            ThemeToken.SCROLL_BAR_THUMB, rgb(74, 74, 74),
            ThemeToken.WINDOW_BACKGROUND_LIGHT, rgb(31, 31, 31),
            ThemeToken.BG_GRAY, rgb(42, 42, 42),
            ThemeToken.SIDE_BAR_BACKGROUND, rgb(38, 38, 38),
            ThemeToken.FONT_WHITE, rgb(255, 255, 255),
            ThemeToken.CHAT_BACKGROUND_WHITE, rgb(30, 30, 30),
            ThemeToken.SIDE_BAR_ITEM_ACTIVE, rgb(58, 58, 58),
            ThemeToken.SIDE_BAR_ITEM_HOVER, rgb(49, 49, 49),
            ThemeToken.SIDE_BAR_DIVIDER, rgb(68, 68, 68),
            ThemeToken.DARKER, rgb(224, 224, 224),
            ThemeToken.WINDOW_BACKGROUND, rgb(32, 32, 32),
            ThemeToken.CARD_BACKGROUND, rgb(44, 44, 44),
            ThemeToken.BADGE_BACKGROUND, rgb(235, 71, 71),
            ThemeToken.TEXT_PRIMARY, rgb(230, 230, 230),
            ThemeToken.TEXT_SECONDARY, rgb(150, 150, 150),
            ThemeToken.DARK, rgb(230, 230, 230),
            ThemeToken.SCROLL_BAR_TRACK_LIGHT, rgb(56, 56, 56),
            ThemeToken.PROGRESS_BAR_START, rgb(96, 158, 74),
            ThemeToken.PROGRESS_BAR_END, rgb(72, 132, 58),
            ThemeToken.FONT_GRAY, rgb(150, 150, 150),
            ThemeToken.FONT_GRAY_DARKER, rgb(150, 150, 150),
            ThemeToken.LEFT_WINDOW_BACKGROUND, rgb(35, 35, 35),
            ThemeToken.ITEM_SELECTED_DARK, rgb(60, 60, 60),
            ThemeToken.ITEM_SELECTED, rgb(60, 60, 60),
            ThemeToken.ITEM_SELECTED_LIGHT, rgb(51, 51, 51),
            ThemeToken.LIGHT_GRAY, rgb(58, 58, 58),
            ThemeToken.DIALOG_BORDER, rgb(58, 58, 58),
            ThemeToken.MAIN_COLOR, rgb(7, 193, 96),
            ThemeToken.MAIN_COLOR_DARKER, rgb(6, 173, 86),
            ThemeToken.MESSAGE_SENT_TEXT, rgb(24, 24, 24)
    ));

    private final String displayName;

    private final Map<ThemeToken, Color> colors;

    Theme(String displayName, Map<ThemeToken, Color> colors) {
        this.displayName = displayName;
        this.colors = colors;
    }

    private static Color rgb(int r, int g, int b) {
        return new Color(r, g, b);
    }

    /**
     * 以键值对形式构造调色板，便于集中维护
     */
    private static Map<ThemeToken, Color> palette(Object... pairs) {
        EnumMap<ThemeToken, Color> map = new EnumMap<>(ThemeToken.class);
        for (int i = 0; i + 1 < pairs.length; i += 2) {
            map.put((ThemeToken) pairs[i], (Color) pairs[i + 1]);
        }
        return map;
    }

    public String getDisplayName() {
        return displayName;
    }

    /**
     * 获取槽位颜色，未定义时回退到浅色主题，避免空指针
     */
    public Color color(ThemeToken token) {
        Color color = colors.get(token);
        if (color != null) {
            return color;
        }
        Color fallback = LIGHT.colors.get(token);
        return fallback != null ? fallback : Color.BLACK;
    }
}