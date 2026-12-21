package cn.shu.wechat.swing.components;

import cn.shu.wechat.swing.adapter.BaseAdapter;
import cn.shu.wechat.swing.adapter.HeaderViewHolder;
import cn.shu.wechat.swing.adapter.ViewHolder;
import lombok.Getter;
import lombok.Setter;
import lombok.extern.log4j.Log4j2;

import javax.swing.*;
import java.awt.*;
import java.awt.event.*;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Created by 舒新胜 on 17-5-30.
 */
@Log4j2
public class RCListView<T extends ViewHolder, M extends BaseAdapter<T>> extends JScrollPane {
    @Getter
    private M adapter;

    @Getter
    private JPanel contentPanel;

    private final int vGap;

    private final int hGap;

    private final List<Rectangle> rectangleList = new ArrayList<>();

    boolean scrollToBottom = false;

    private AdjustmentListener adjustmentListener;

    private MouseAdapter mouseAdapter;

    private ScrollUI scrollUI;

    // 监听滚动到顶部事件
    @Setter
    private ScrollToTopListener scrollToTopListener;

    // 滚动事件
    @Setter
    private ScrollListener scrollListener;

    private boolean scrollBarPressed = false;

    private int lastScrollValue = -1;

    private static int lastItemCount = 0;

    private MouseAdapter scrollMouseListener;

    private boolean scrollAttachMouseListener = false;

    private boolean messageLoading = false;

    private long lastWheelTime = 0;

    /**
     * 滚动条自动隐藏：显示时的滑轨/滑块颜色
     */
    private Color autoHideThumbColor;

    private Color autoHideTrackColor;

    /**
     * 停止滚动后延迟隐藏滚动条的定时器
     */
    private Timer autoHideTimer;

    /**
     * 滚动条是否已开启自动隐藏
     */
    private boolean autoHideScrollBarEnabled = false;

    /**
     * 置为 true 时跳过 contentPanel.remove(int) 中的监听器清理。
     * 仅供 notifyItemMoved 移动组件时临时使用：组件并未被丢弃，摘除监听器会使其失去交互能力
     */
    private boolean suppressListenerCleanup = false;

    public RCListView() {
        this(0, 0);
    }

    public RCListView(int hGap, int vGap) {
        this.vGap = vGap;
        this.hGap = hGap;

        initComponents();
        setListeners();
    }

    public void setScrollHiddenOnMouseLeave(JComponent component) {
        if (scrollMouseListener == null) {

            scrollMouseListener = new MouseAdapter() {
                @Override
                public void mouseEntered(MouseEvent e) {
                    setScrollBarColor(Colors.SCROLL_BAR_THUMB, Colors.WINDOW_BACKGROUND);
                    getVerticalScrollBar().repaint();

                    super.mouseEntered(e);
                }

                @Override
                public void mouseExited(MouseEvent e) {
                    setScrollBarColor(Colors.WINDOW_BACKGROUND, Colors.WINDOW_BACKGROUND);
                    getVerticalScrollBar().repaint();

                    super.mouseExited(e);
                }
            };
        }

        if (!scrollAttachMouseListener) {
            getVerticalScrollBar().addMouseListener(scrollMouseListener);
            scrollAttachMouseListener = true;
        }

        component.addMouseListener(scrollMouseListener);
    }

    /**
     * 设置滚动条的颜色，此方法必须在setAdapter()方法之前执行
     *
     * @param thumbColor
     * @param trackColor
     */
    public void setScrollBarColor(Color thumbColor, Color trackColor) {
        if (scrollUI == null) {
            scrollUI = new ScrollUI(thumbColor, trackColor);
            this.getVerticalScrollBar().setUI(scrollUI);
        } else {
            scrollUI.setThumbColor(thumbColor);
            scrollUI.setTrackColor(trackColor);
        }
        //this.getVerticalScrollBar().setUI(new ScrollUI(thumbColor, trackColor));
    }

    /**
     * 滚动条自动隐藏：默认不可见，滚动时露出，停止滚动 1.2 秒后再次隐藏。
     * 只切换滑块颜色，不改变滚动条占位宽度，避免内容重排闪烁。
     *
     * @param thumbColor 显示时的滑块颜色
     * @param trackColor 滑轨颜色（隐藏时滑块也用该色，色差消失即为视觉隐藏）
     */
    public void enableAutoHideScrollBar(Color thumbColor, Color trackColor) {
        this.autoHideThumbColor = thumbColor;
        this.autoHideTrackColor = trackColor;
        if (autoHideTimer == null) {
            autoHideTimer = new Timer(1200, e -> hideScrollBar());
            autoHideTimer.setRepeats(false);
        }
        hideScrollBar();
        if (autoHideScrollBarEnabled) {
            return;
        }
        autoHideScrollBarEnabled = true;

        // 滚轮滚动时露出滚动条；鼠标停在滚动条上或拖拽滑块时同样保持可见
        MouseWheelListener showOnWheel = e -> showScrollBarTemporarily();
        addMouseWheelListener(showOnWheel);
        getVerticalScrollBar().addMouseWheelListener(showOnWheel);
        getVerticalScrollBar().addMouseListener(new MouseAdapter() {
            @Override
            public void mouseEntered(MouseEvent e) {
                showScrollBarTemporarily();
            }

            @Override
            public void mousePressed(MouseEvent e) {
                showScrollBarTemporarily();
            }
        });
        getVerticalScrollBar().addMouseMotionListener(new MouseMotionAdapter() {
            @Override
            public void mouseDragged(MouseEvent e) {
                showScrollBarTemporarily();
            }
        });
    }

    /**
     * 露出滚动条并重置隐藏倒计时
     */
    private void showScrollBarTemporarily() {
        if (scrollUI == null) {
            return;
        }
        scrollUI.setThumbColor(autoHideThumbColor);
        scrollUI.setTrackColor(autoHideTrackColor);
        getVerticalScrollBar().repaint();
        if (autoHideTimer != null) {
            autoHideTimer.restart();
        }
    }

    /**
     * 隐藏滚动条：滑块与滑轨同色
     */
    private void hideScrollBar() {
        if (scrollUI == null) {
            return;
        }
        scrollUI.setThumbColor(autoHideTrackColor);
        scrollUI.setTrackColor(autoHideTrackColor);
        getVerticalScrollBar().repaint();
    }

    private void initComponents() {
        contentPanel = new JPanel(){
            @Override
            public void remove(int index) {
                if (!suppressListenerCleanup) {
                    adapter.removeAllListenersRecursively(getItem(index));
                }
                super.remove(index);
            }

            @Override
            public void removeAll() {
                for (Component component : getComponents()) {
                    adapter.removeAllListenersRecursively(component);
                }
                super.removeAll();
            }
        };
        contentPanel.setLayout(new VerticalFlowLayout(VerticalFlowLayout.TOP, hGap, vGap, true, false));
        contentPanel.setBackground(Colors.WINDOW_BACKGROUND);
        contentPanel.setDoubleBuffered(true);
        this.getViewport().setScrollMode(JViewport.BACKINGSTORE_SCROLL_MODE);
        this.setViewportView(contentPanel);
        this.setBorder(null);
        this.getVerticalScrollBar().setUnitIncrement(25);
        this.getVerticalScrollBar().setUI(new ScrollUI());
    }

    private void setListeners() {
        adjustmentListener = new AdjustmentListener() {
            @Override
            public void adjustmentValueChanged(AdjustmentEvent evt) {
                setScrollBarColor(Colors.SCROLL_BAR_THUMB, Colors.WINDOW_BACKGROUND);
                // 之所以要加上!scrollBarPressed这个条件，scrollBar在顶部的时间，scrollbar点击和释放都分别会触发adjustmentValueChanged这个事件
                // 所以只让scrollBar释放的时候触发这个回调
                // !scrollToBottom 这个条件保证在自动滚动到底部之前，不会调用此回调
                //初始的时候才会调用  滑动滚动条会调用
                if (evt.getValue() == 0 && evt.getValue() != lastScrollValue && scrollToTopListener != null && !scrollBarPressed && !scrollToBottom && !messageLoading) {
                    messageLoading = true;
                    scrollToTopListener.onScrollToTop();
                    messageLoading = false;
                }

                if (evt.getAdjustmentType() == AdjustmentEvent.TRACK && scrollToBottom) {
                    getVerticalScrollBar().setValue(getVerticalScrollBar().getModel().getMaximum()
                            - getVerticalScrollBar().getModel().getExtent());
                }
                if (scrollListener != null){
                    scrollListener.onScroll(evt.getValue()
                            ,evt.getAdjustable().getMaximum());
                }
                lastScrollValue = evt.getValue();
            }
        };

        mouseAdapter = new MouseAdapter() {
            @Override
            public void mousePressed(MouseEvent e) {
                scrollToBottom = false;
                scrollBarPressed = true;
                super.mouseEntered(e);
            }

            @Override
            public void mouseReleased(MouseEvent e) {
                scrollBarPressed = false;
                super.mouseReleased(e);
            }

            @Override
            public void mouseWheelMoved(MouseWheelEvent e) {
                // 如果两次鼠标滚轮间隔小于1秒，则忽略
                if (System.currentTimeMillis() - lastWheelTime < 100 || messageLoading) {
                    lastWheelTime = System.currentTimeMillis();
                    return;
                }
                //之所以!getVerticalScrollBar().isVisible()是因为 滚动条显示会触发上面的adjustmentValueChanged，导致调用两次
                lastWheelTime = System.currentTimeMillis();
                if (!getVerticalScrollBar().isVisible() && getVerticalScrollBar().getValue() <= getVerticalScrollBar().getUnitIncrement()) {
                    //滚轮滑动会调用
                    System.out.println("鼠标滚轮到顶，自动加载");
                    if (scrollToTopListener != null) {
                        messageLoading = true;
                        scrollToTopListener.onScrollToTop();
                        messageLoading = false;
                    }

                }

                scrollToBottom = false;
                super.mouseWheelMoved(e);
            }
        };

        getVerticalScrollBar().addAdjustmentListener(adjustmentListener);
        getVerticalScrollBar().addMouseListener(mouseAdapter);
        addMouseListener(mouseAdapter);
        addMouseWheelListener(mouseAdapter);
    }

    public void setAutoScrollToBottom() {
        scrollToBottom = true;
    }

    public void setAutoScrollToTop() {
        scrollToBottom = false;
        getVerticalScrollBar().setValue(1);
    }

    public void fillComponents() {
        if (adapter == null) {
            return;
        }

        lastItemCount = adapter.getCount();
        for (int i = 0; i < adapter.getCount(); i++) {
            int viewType = adapter.getItemViewType(i);
            //联系人列表的 Header
            HeaderViewHolder headerViewHolder = adapter.onCreateHeaderViewHolder(viewType, i);
            if (headerViewHolder != null) {
                adapter.onBindHeaderViewHolder(headerViewHolder, i);
                contentPanel.add(headerViewHolder);
                rectangleList.add(headerViewHolder.getBounds());
            }
            T holder = adapter.onCreateViewHolder(viewType, 0, i);
            adapter.onBindViewHolder(holder, i);
            contentPanel.add(holder);
        }

    }

    public void setAdapter(M adapter) {
        this.adapter = adapter;

        fillComponents();
        //scrollToPosition(0);
    }

    public void setContentPanelBackground(Color color) {
        contentPanel.setOpaque(true);
        contentPanel.setBackground(color);
    }

    public void scrollToPosition(int value) {
        getVerticalScrollBar().setValue(value);
    }

    /**
     * 获取滚动条在底部时显示的条目数
     */
    private int getLastVisibleItemCount() {
        int height = getHeight();

        int elemHeight = 0;
        int count = 0;
        for (int i = contentPanel.getComponentCount() - 1; i >= 0; i--) {
            count++;
            int h = contentPanel.getComponent(i).getHeight() + 20;
            elemHeight += h;

            if (elemHeight >= height) {
                break;
            }
        }

        return count;
    }


    /**
     * 重绘整个listView
     */
    public void notifyDataSetChanged(boolean keepSize) {
        if (keepSize) {
            if (lastItemCount == adapter.getCount()) {
                // 保持原来内容面板的宽高，避免滚动条长度改变或可见状态改变时闪屏
                contentPanel.setPreferredSize(new Dimension(contentPanel.getWidth(), contentPanel.getHeight()));
            }
        }

        contentPanel.removeAll();
        fillComponents();
        contentPanel.revalidate();
        contentPanel.repaint();

    }

    /**
     * 将组件从 from 位置移动到 to 位置。
     * 仅调整视图 z 序并局部重排，不重建、不重绑其它任何组件；
     * 数据层的顺序调整须由调用方先行完成（如 list.addFirst(list.remove(from))），
     * 移动后视图索引 k 与数据索引 k 重新对齐。
     * 不适用于带 Header 的列表（Header 的 z 序位置不随数据索引调整）。
     */
    public void notifyItemMoved(int from, int to) {
        int count = contentPanel.getComponentCount();
        if (from < 0 || from >= count || to < 0 || to >= count || from == to) {
            return;
        }
        Component comp = contentPanel.getComponent(from);
        suppressListenerCleanup = true;
        try {
            //组件先从容器移除，再插入到目标 z 序位置；
            //跳过 remove(int) 重写里的监听器清理，避免移动后的组件失去点击等交互
            contentPanel.remove(from);
            contentPanel.add(comp, Math.min(to, contentPanel.getComponentCount()));
        } finally {
            suppressListenerCleanup = false;
        }
        contentPanel.revalidate();
        contentPanel.repaint();
    }



    /**
     * 重绘指定区间内的元素
     *
     * @param startPosition 开始位置
     * @param count 数量
     */
    public void notifyItemRangeInsertedHead(int startPosition, int count) {
        JViewport viewport = this.getViewport();

// 1. 记录当前视口位置（以像素为单位）
        Point viewPosBefore = viewport.getViewPosition();
        int heightBefore = viewport.getViewSize().height;
        //从下往上
        for (int i = count - 1; i >= startPosition; i--) {
            int viewType = adapter.getItemViewType(i);
            int subViewType = adapter.getItemSubViewType(i);
            T holder = adapter.onCreateViewHolder(viewType, subViewType, i);

            adapter.onBindViewHolder(holder, i);
            contentPanel.add(holder, startPosition);
        }

        contentPanel.revalidate();
        contentPanel.repaint();
        contentPanel.doLayout(); // 强制立即布局
        SwingUtilities.invokeLater(new Runnable() {
            @Override
            public void run() {
                int heightAfter = viewport.getPreferredSize().height;
                int delta = heightAfter - heightBefore;
                viewport.setViewPosition(new Point(viewPosBefore.x, viewPosBefore.y + delta));
            }
        });

    }

    /**
     * 从元素集合start处开始取count个追加到UI末尾
     * @param start 元素开始位置
     * @param count 追加数量
     */
    public void notifyItemAppend(int start,int count){
        for (int i = start; i <start+ count; i++)
        {
            Map positionMap = adapter.getPositionMap();
            if (positionMap!=null && positionMap.containsKey(i)){
                //添加标签
                HeaderViewHolder holder = adapter.onCreateHeaderViewHolder(0,i);
                adapter.onBindHeaderViewHolder((HeaderViewHolder) holder, i);
                contentPanel.add(holder, -1);
            }

            int viewType = adapter.getItemViewType(i);
            T holder = adapter.onCreateViewHolder(viewType, 0, i);
            adapter.onBindViewHolder(holder, i);
            contentPanel.add(holder, -1);



        }
        contentPanel.revalidate();
        contentPanel.repaint();
    }

    /**
     * 重绘指定位置的元素
     *
     * @param position 元素位置  不包括map的位置
     */
    public void notifyItemChanged(int position) {
        //contentPanel.remove(position);
        //int viewType = adapter.getItemViewType(position);
        //ViewHolder holder = adapter.onCreateViewHolder(viewType);
        //加入 0位置有个map，0对应也有一个元素，此时元素在view中的位置应是1
        Map<Integer, String> positionMap = adapter.getPositionMap();
        int i = 0;
        if (positionMap != null) {
            for (Integer integer : positionMap.keySet()) {
                if (integer <= position) {
                    i++;
                }
            }
        }

        T holder = (T) getItem(position + i);
        if (holder instanceof HeaderViewHolder) {
            adapter.onBindHeaderViewHolder((HeaderViewHolder) holder, position);
        } else {
            //元素pos
            adapter.onBindViewHolder(holder, position);
        }
        holder.repaint();
    }

    /**
     * 重绘指定位置的元素
     *
     * @param position 元素位置  不包括map的位置
     */
    public void notifyItemChanged(T viewHolder, int position) {

        Map<Integer, String> positionMap = adapter.getPositionMap();
        int i = 0;
        if (positionMap != null) {
            for (Integer integer : positionMap.keySet()) {
                if (integer <= position) {
                    i++;
                }
            }
        }
        if (viewHolder instanceof HeaderViewHolder) {
            adapter.onBindHeaderViewHolder((HeaderViewHolder) viewHolder, position);
        } else {
            //元素pos
            adapter.onBindViewHolder(viewHolder, position);
        }
        viewHolder.repaint();
    }



    public T notifyItemInserted(int position, boolean end) {
        int viewType = adapter.getItemViewType(position);
        int subViewType = adapter.getItemSubViewType(position);
        T holder = adapter.onCreateViewHolder(viewType, subViewType, position);

        adapter.onBindViewHolder(holder, position);

        position = end ? -1 : position;
        //如果之前的数据添加失败 数据项和panel组件数量对不上，这时添加到末尾
        position = Math.min(contentPanel.getComponentCount(), position);

        JViewport viewport = this.getViewport();

// 1. 记录当前视口位置（以像素为单位）
        Point viewPosBefore = viewport.getViewPosition();
        int heightBefore = viewport.getViewSize().height;

        contentPanel.add(holder, position);
        contentPanel.revalidate();
        contentPanel.repaint();
        SwingUtilities.invokeLater(() -> {
            int heightAfter = viewport.getPreferredSize().height;
            int delta = heightAfter - heightBefore;
            viewport.setViewPosition(new Point(viewPosBefore.x, viewPosBefore.y + delta));
            viewport.revalidate();
            viewport.repaint();
        });

        return holder;
    }

    /**
     * 局部插入：将一个已创建并绑定完成的组件插入视图指定位置。
     * 不重建、不重绑其它组件，也不做视口位置补偿（区别于 notifyItemInserted(int, boolean)）。
     * 适用于新会话置顶等高频头部插入场景；数据层的插入须由调用方先行完成，
     * 且传入的组件不能是当前已挂在视图中的实例，否则会被移位而非插入。
     *
     * @param holder   已绑定数据的组件
     * @param position 视图插入位置
     */
    public void notifyItemInserted(T holder, int position) {
        if (position < 0 || position > contentPanel.getComponentCount()) {
            position = contentPanel.getComponentCount();
        }
        adapter.onBindViewHolder(holder, position);
        contentPanel.add(holder, position);
        contentPanel.revalidate();
        contentPanel.repaint();
    }

    /**
     * 移除某一项
     * @param position 位置
     */
    public void notifyItemRemoved(int position) {
        notifyItemRemoved(position,position+1);
    }

    public void notifyItemRemoved(int start, int end) {
        if (start < 0  || start >= end) {
            log.error("参数非法");
            return; // 参数非法，避免异常
        }
        end = Math.min(end ,contentPanel.getComponentCount());
        int count = end - start;
        for (int i = 0; i < count; i++) {
            // 每次都移除start位置，组件自动前移
            contentPanel.remove(start);

        }

        contentPanel.revalidate();
        contentPanel.repaint();
    }

    public Component getItem(int n) {
        return contentPanel.getComponent(n);
    }

    /**
     * 获取列表中所有的ViewHolder项目，不包括HeaderViewHolder
     *
     * @return 所有的ViewHolder项目
     */
    public List<T> getItems() {
        Component[] components = contentPanel.getComponents();
        List<T> viewHolders = new ArrayList<>();
        for (Component com : components) {
            if (!(com instanceof HeaderViewHolder)) {
                viewHolders.add((T) com);
            }
        }

        return viewHolders;
    }

    public interface ScrollToTopListener {
        void onScrollToTop();
    }
    public interface ScrollListener {
        void onScroll(int curr,int max);
    }

}
