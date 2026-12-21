package cn.shu.wechat.swing.adapter;

import cn.shu.wechat.swing.components.Colors;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;

/**
 * 列表条目基类（联系人、搜索结果等与会话列表并排的列表共用）。
 * 统一行高、左右内边距、头像与文字的间距，以及悬浮/选中态的圆角高亮块，
 * 避免各列表与 {@link cn.shu.wechat.swing.adapter.room.RoomItemViewHolder} 出现细微差异。
 *
 * @author 舒新胜
 */
public abstract class ListItemViewHolder extends ViewHolder {

    /**
     * 行高，与会话列表一致
     */
    public static final int HEIGHT = 64;

    /**
     * 高亮块圆角
     */
    private static final int ARC = 10;

    /**
     * 高亮块左右留白
     */
    private static final int PADDING_X = 6;

    /**
     * 高亮块上下留白
     */
    private static final int PADDING_Y = 3;

    /**
     * 行左侧内边距：高亮块留白 + 8
     */
    public static final int PADDING_LEFT = PADDING_X + 8;

    /**
     * 行右侧内边距
     */
    public static final int PADDING_RIGHT = 12;

    /**
     * 头像与文字之间的距离
     */
    public static final int CONTENT_INSET_LEFT = 10;

    private ItemState state = ItemState.NORMAL;

    protected ListItemViewHolder() {
        setPreferredSize(new Dimension(100, HEIGHT));
        setBackground(Colors.LEFT_WINDOW_BACKGROUND);
        setOpaque(true);
        setForeground(Colors.DARK);
        setBorder(new EmptyBorder(0, PADDING_LEFT, 0, PADDING_RIGHT));
    }

    /**
     * 更新条目状态，只改变绘制，不触发重新布局
     */
    public void setItemState(ItemState state) {
        if (this.state == state) {
            return;
        }
        this.state = state;
        repaint();
    }

    public ItemState getItemState() {
        return state;
    }

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        if (state == ItemState.NORMAL) {
            return;
        }
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setColor(state == ItemState.SELECTED ? Colors.ITEM_SELECTED : Colors.ITEM_SELECTED_LIGHT);
        g2.fillRoundRect(PADDING_X, PADDING_Y,
                getWidth() - PADDING_X * 2, getHeight() - PADDING_Y * 2, ARC, ARC);
        g2.dispose();
    }

    /**
     * 条目状态
     */
    public enum ItemState {
        /**
         * 普通
         */
        NORMAL,
        /**
         * 鼠标悬浮
         */
        HOVER,
        /**
         * 当前选中
         */
        SELECTED
    }
}