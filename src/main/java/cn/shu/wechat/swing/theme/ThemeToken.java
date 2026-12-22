package cn.shu.wechat.swing.theme;

/**
 * 界面配色槽位。
 * 每个槽位在浅色/深色主题下各有独立取值，{@code Colors} 中的静态字段即这些槽位的动态视图，
 * 因此切换主题时无需重建界面，重绘即可生效。
 *
 * @author 舒新胜
 */
public enum ThemeToken {
    /**
     * 警告/错误红
     */
    RED,
    /**
     * 纯黑文字（气泡内正文等）
     */
    FONT_BLACK,
    /**
     * 阴影/分割线
     */
    SHADOW,
    /**
     * 群头像背景
     */
    GROUP_AVATAR_BACKGROUND,
    /**
     * 滚动条滑块
     */
    SCROLL_BAR_THUMB,
    /**
     * 标题栏背景
     */
    WINDOW_BACKGROUND_LIGHT,
    /**
     * 次级窗口背景
     */
    BG_GRAY,
    /**
     * 最左侧导航栏背景
     */
    SIDE_BAR_BACKGROUND,
    /**
     * 白色（彩色按钮上的文字）
     */
    FONT_WHITE,
    /**
     * 聊天内容区背景
     */
    CHAT_BACKGROUND_WHITE,
    /**
     * 导航按钮选中背景
     */
    SIDE_BAR_ITEM_ACTIVE,
    /**
     * 导航按钮悬浮背景
     */
    SIDE_BAR_ITEM_HOVER,
    /**
     * 导航栏内部分割线
     */
    SIDE_BAR_DIVIDER,
    /**
     * 深色文字（用于浅色背景上的标题）
     */
    DARKER,
    /**
     * 通用窗口背景
     */
    WINDOW_BACKGROUND,
    /**
     * 卡片背景（输入区等）
     */
    CARD_BACKGROUND,
    /**
     * 未读角标背景
     */
    BADGE_BACKGROUND,
    /**
     * 主文字颜色
     */
    TEXT_PRIMARY,
    /**
     * 次要文字颜色
     */
    TEXT_SECONDARY,
    /**
     * 通用深色文字
     */
    DARK,
    /**
     * 浅色轨道/分割线
     */
    SCROLL_BAR_TRACK_LIGHT,
    /**
     * 进度条起始色
     */
    PROGRESS_BAR_START,
    /**
     * 进度条结束色
     */
    PROGRESS_BAR_END,
    /**
     * 灰色文字
     */
    FONT_GRAY,
    /**
     * 深灰文字
     */
    FONT_GRAY_DARKER,
    /**
     * 会话列表背景
     */
    LEFT_WINDOW_BACKGROUND,
    /**
     * 列表项选中（深）
     */
    ITEM_SELECTED_DARK,
    /**
     * 列表项选中
     */
    ITEM_SELECTED,
    /**
     * 列表项选中（浅）
     */
    ITEM_SELECTED_LIGHT,
    /**
     * 极浅灰（边框）
     */
    LIGHT_GRAY,
    /**
     * 对话框描边
     */
    DIALOG_BORDER,
    /**
     * 品牌绿
     */
    MAIN_COLOR,
    /**
     * 品牌绿（按下）
     */
    MAIN_COLOR_DARKER,
    /**
     * 自己发出的消息文字（绿色气泡上的正文）
     */
    MESSAGE_SENT_TEXT
}