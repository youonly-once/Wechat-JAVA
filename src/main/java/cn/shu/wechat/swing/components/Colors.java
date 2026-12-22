package cn.shu.wechat.swing.components;

import cn.shu.wechat.swing.theme.ThemeColor;
import cn.shu.wechat.swing.theme.ThemeToken;

import java.awt.*;

/**
 * 全局配色。
 * <p>
 * 这里的颜色都是"主题感知"的动态颜色，实际 RGB 由 {@link cn.shu.wechat.swing.theme.ThemeManager}
 * 按当前主题解析，因此组件只在创建时取一次颜色，切换主题后重绘即可自动生效。
 * 浅色主题下的层次为：最左侧导航栏略深、会话列表近白、内容区纯白。
 *
 * @author 舒新胜
 */
public class Colors {
    public static final Color RED = ThemeColor.of(ThemeToken.RED);
    public static final Color FONT_BLACK = ThemeColor.of(ThemeToken.FONT_BLACK);
    public static final Color SHADOW = ThemeColor.of(ThemeToken.SHADOW);
    public static final Color GROUP_AVATAR_BACKGROUND = ThemeColor.of(ThemeToken.GROUP_AVATAR_BACKGROUND);
    public static final Color SCROLL_BAR_THUMB = ThemeColor.of(ThemeToken.SCROLL_BAR_THUMB);

    public static final Color WINDOW_BACKGROUND_LIGHT = ThemeColor.of(ThemeToken.WINDOW_BACKGROUND_LIGHT);
    public static final Color BG_GRAY = ThemeColor.of(ThemeToken.BG_GRAY);
    /**
     * 最左侧导航栏背景色
     */
    public static final Color SIDE_BAR_BACKGROUND = ThemeColor.of(ThemeToken.SIDE_BAR_BACKGROUND);
    public static final Color FONT_WHITE = ThemeColor.of(ThemeToken.FONT_WHITE);
    public static final Color CHAT_BACKGROUND_WHITE = ThemeColor.of(ThemeToken.CHAT_BACKGROUND_WHITE);
    /**
     * 导航按钮选中态背景
     */
    public static final Color SIDE_BAR_ITEM_ACTIVE = ThemeColor.of(ThemeToken.SIDE_BAR_ITEM_ACTIVE);
    /**
     * 导航按钮悬浮态背景
     */
    public static final Color SIDE_BAR_ITEM_HOVER = ThemeColor.of(ThemeToken.SIDE_BAR_ITEM_HOVER);
    /**
     * 导航栏内部分割线颜色
     */
    public static final Color SIDE_BAR_DIVIDER = ThemeColor.of(ThemeToken.SIDE_BAR_DIVIDER);
    public static final Color DARKER = ThemeColor.of(ThemeToken.DARKER);
    public static final Color WINDOW_BACKGROUND = ThemeColor.of(ThemeToken.WINDOW_BACKGROUND);
    /**
     * 卡片（输入区等）背景色
     */
    public static final Color CARD_BACKGROUND = ThemeColor.of(ThemeToken.CARD_BACKGROUND);
    /**
     * 未读角标背景色
     */
    public static final Color BADGE_BACKGROUND = ThemeColor.of(ThemeToken.BADGE_BACKGROUND);
    /**
     * 主文字颜色
     */
    public static final Color TEXT_PRIMARY = ThemeColor.of(ThemeToken.TEXT_PRIMARY);
    /**
     * 次要文字颜色
     */
    public static final Color TEXT_SECONDARY = ThemeColor.of(ThemeToken.TEXT_SECONDARY);
    public static final Color DARK = ThemeColor.of(ThemeToken.DARK);
    public static final Color SCROLL_BAR_TRACK_LIGHT = ThemeColor.of(ThemeToken.SCROLL_BAR_TRACK_LIGHT);
    public static final Color PROGRESS_BAR_START = ThemeColor.of(ThemeToken.PROGRESS_BAR_START);
    public static final Color PROGRESS_BAR_END = ThemeColor.of(ThemeToken.PROGRESS_BAR_END);
    public static final Color FONT_GRAY = ThemeColor.of(ThemeToken.FONT_GRAY);
    public static final Color FONT_GRAY_DARKER = ThemeColor.of(ThemeToken.FONT_GRAY_DARKER);
    public static final Color LEFT_WINDOW_BACKGROUND = ThemeColor.of(ThemeToken.LEFT_WINDOW_BACKGROUND);
    public static final Color ITEM_SELECTED_DARK = ThemeColor.of(ThemeToken.ITEM_SELECTED_DARK);
    public static final Color ITEM_SELECTED = ThemeColor.of(ThemeToken.ITEM_SELECTED);
    public static final Color ITEM_SELECTED_LIGHT = ThemeColor.of(ThemeToken.ITEM_SELECTED_LIGHT);
    public static final Color LIGHT_GRAY = ThemeColor.of(ThemeToken.LIGHT_GRAY);
    public static final Color DIALOG_BORDER = ThemeColor.of(ThemeToken.DIALOG_BORDER);
    public static final Color MAIN_COLOR = ThemeColor.of(ThemeToken.MAIN_COLOR);
    public static final Color MAIN_COLOR_DARKER = ThemeColor.of(ThemeToken.MAIN_COLOR_DARKER);
    /**
     * 自己发出的消息文字颜色。
     * 绿色气泡使用固定的浅绿底图，两套主题下都需要深色文字才能保证对比度
     */
    public static final Color MESSAGE_SENT_TEXT = ThemeColor.of(ThemeToken.MESSAGE_SENT_TEXT);
}