package cn.shu.wechat.swing.adapter.room;

import cn.shu.wechat.swing.adapter.ViewHolder;
import cn.shu.wechat.swing.components.Colors;
import cn.shu.wechat.swing.components.GBC;
import cn.shu.wechat.swing.components.UnreadBadgeLabel;
import cn.shu.wechat.utils.FontUtil;
import cn.shu.wechat.utils.IconUtil;

import javax.swing.*;
import javax.swing.border.LineBorder;
import java.awt.*;

/**
 * 会话列表项。
 * 选中/悬浮态使用圆角背景块绘制，避免整行生硬的色块切换。
 *
 * @author 舒新胜
 * @date 17-5-30
 */
public class RoomItemViewHolder extends ViewHolder {

    public static final int HEIGHT = 64;

    public JLabel avatar = new JLabel();
    public JLabel roomName = new JLabel();
    public JLabel brief = new JLabel();
    public JLabel time = new JLabel();
    /**
     * 背景块圆角
     */
    private static final int ARC = 10;
    public JLabel mutePoint = new JLabel();
    //有人@我
    public JLabel atMe = new JLabel("【有人@我】");
    /**
     * 背景块左右留白
     */
    private static final int PADDING_X = 6;
    /**
     * 背景块上下留白
     */
    private static final int PADDING_Y = 3;
    /**
     * 右侧内容距列表边缘的距离
     */
    private static final int PADDING_RIGHT = 12;
    public UnreadBadgeLabel unreadCount = new UnreadBadgeLabel();
    private ItemState state = ItemState.NORMAL;

    public RoomItemViewHolder() {
        initComponents();
        initView();
    }

    protected RoomItemsAdapter.RoomItemAbstractMouseListener mouseListener;

    /**
     * 更新会话项状态，只改变绘制，不触发重新布局
     */
    public void setItemState(ItemState state) {
        if (this.state == state) {
            return;
        }
        this.state = state;
        repaint();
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

    private void initComponents() {
        setPreferredSize(new Dimension(100, HEIGHT));
        setBackground(Colors.LEFT_WINDOW_BACKGROUND);
        setOpaque(true);
        setBorder(null);
        setForeground(Colors.DARK);

        avatar.setVerticalAlignment(SwingConstants.CENTER);

        // 字号由 FontUtil 统一按设备像素取整，125%/150% 缩放下字形都能落在整数像素上
        roomName.setFont(FontUtil.getDefaultFont(16));
        roomName.setForeground(Colors.TEXT_PRIMARY);
        // 会话名/摘要可能很长，允许被压缩，避免挤压右侧时间与未读角标
        roomName.setMinimumSize(new Dimension(0, 0));

        brief.setForeground(Colors.TEXT_SECONDARY);
        brief.setFont(FontUtil.getDefaultFont(14));
        brief.setMinimumSize(new Dimension(0, 0));

        atMe.setVisible(false);
        atMe.setForeground(Colors.RED);
        atMe.setFont(FontUtil.getDefaultFont(14));

        time.setForeground(Colors.TEXT_SECONDARY);
        time.setFont(FontUtil.getDefaultFont(14));

        mutePoint.setIcon(IconUtil.getIcon(this, "/image/red_point.png"));
        mutePoint.setVisible(false);
        mutePoint.setHorizontalAlignment(SwingConstants.CENTER);
        mutePoint.setVerticalAlignment(SwingConstants.CENTER);
    }

    private void initView() {
        // 使用 BorderLayout 固定三段结构：头像、文字区、右侧时间与角标。
        // 相比 GridBag 的权重收缩，文字区能稳定获得剩余宽度，不会因为长文本被压成 0 宽
        setLayout(new BorderLayout(0, 0));
        setBorder(new javax.swing.border.EmptyBorder(0, PADDING_X + 8, 0, PADDING_RIGHT));

        JPanel centerPanel = new JPanel();
        centerPanel.setOpaque(false);
        centerPanel.setLayout(new BoxLayout(centerPanel, BoxLayout.Y_AXIS));
        centerPanel.setBorder(new javax.swing.border.EmptyBorder(10, 10, 10, 8));

        JPanel nameRow = new JPanel(new BorderLayout());
        nameRow.setOpaque(false);
        nameRow.add(roomName, BorderLayout.CENTER);
        nameRow.setAlignmentX(Component.LEFT_ALIGNMENT);

        JPanel briefRow = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
        briefRow.setOpaque(false);
        briefRow.setAlignmentX(Component.LEFT_ALIGNMENT);
        briefRow.add(atMe);
        briefRow.add(brief);

        centerPanel.add(nameRow);
        centerPanel.add(Box.createVerticalStrut(2));
        centerPanel.add(briefRow);

        JPanel rightPanel = new JPanel(new BorderLayout());
        rightPanel.setOpaque(false);
        rightPanel.setBorder(new javax.swing.border.EmptyBorder(10, 6, 10, 0));
        rightPanel.add(time, BorderLayout.NORTH);

        JPanel badgePanel = new JPanel(new FlowLayout(FlowLayout.RIGHT, 0, 0));
        badgePanel.setOpaque(false);
        badgePanel.add(mutePoint);
        badgePanel.add(unreadCount);
        badgePanel.setBorder(new javax.swing.border.EmptyBorder(8, 0, 0, 0));
        // 角标区占满时间下方的剩余空间，并让静音点/未读角标在其中垂直居中：
        // FlowLayout 的行固定贴在容器顶部，直接作为 CENTER 会让角标紧挨时间、下方留空
        JPanel badgeWrapper = new JPanel(new GridBagLayout());
        badgeWrapper.setOpaque(false);
        badgeWrapper.add(badgePanel, new GBC(0, 0).setWeight(1, 1).setAnchor(GBC.EAST));
        rightPanel.add(badgeWrapper, BorderLayout.CENTER);

        add(avatar, BorderLayout.WEST);
        add(centerPanel, BorderLayout.CENTER);
        add(rightPanel, BorderLayout.EAST);
    }

    /**
     * 会话项状态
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
         * 当前打开
         */
        SELECTED
    }
}