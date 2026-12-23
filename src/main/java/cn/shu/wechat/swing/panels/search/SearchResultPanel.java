package cn.shu.wechat.swing.panels.search;

import cn.shu.wechat.entity.SearchResultItem;
import cn.shu.wechat.swing.adapter.search.SearchResultItemsAdapter;
import cn.shu.wechat.swing.components.Colors;
import cn.shu.wechat.swing.panels.ParentAvailablePanel;
import lombok.Getter;
import lombok.Setter;

import javax.swing.*;
import java.util.List;

/**
 * 搜索结果列表
 * Created by 舒新胜 on 17-6-21.
 */
public abstract class SearchResultPanel extends ParentAvailablePanel {

    /**
     * 自己所在布局管理器的名称
     */
    @Getter
    private final String selfName;

    @Getter
    private JLabel tipLabel;

    /**
     * 滚动到底部时向外部请求下一页数据
     */
    public interface LoadMoreListener {
        void onLoadMore();
    }

    @Setter
    private LoadMoreListener loadMoreListener;

    /**
     * 是否还有更多数据待加载
     */
    @Setter
    private volatile boolean hasMore = false;

    /**
     * 是否正在加载更多，避免滚动事件重复触发请求
     */
    private volatile boolean loadingMore = false;

    public SearchResultPanel(JPanel parent, String selfName) {
        super(parent);
        this.selfName = selfName;
        initComponents();
    }

    /**
     * 列表滚动到底部时调用，满足条件才向监听者请求下一页数据
     */
    protected void requestLoadMore() {
        if (!hasMore || loadingMore || loadMoreListener == null) {
            return;
        }
        loadingMore = true;
        loadMoreListener.onLoadMore();
    }

    /**
     * 追加一页数据到列表末尾
     *
     * @param data    新一页数据
     * @param hasMore 是否还有更多数据
     */
    public void appendData(List<SearchResultItem> data, boolean hasMore) {
    }

    /**
     * 结束本次加载更多，允许下一次滚动触发
     */
    public void onLoadMoreFinished() {
        loadingMore = false;
    }

    /**
     * 重置加载更多状态，新的搜索结果应用时调用
     */
    protected void resetLoadMoreState() {
        hasMore = false;
        loadingMore = false;
    }

    private void initComponents() {
        this.setBackground(Colors.LEFT_WINDOW_BACKGROUND);

        tipLabel = new JLabel("无搜索结果");
        tipLabel.setHorizontalAlignment(SwingConstants.CENTER);
        tipLabel.setForeground(Colors.DARK);
        tipLabel.setVisible(false);
    }

    public abstract void setData(List<SearchResultItem> data);

    /**
     * 重绘整个列表
     */
    public abstract void notifyDataSetChanged(boolean keepSize);


    /**
     * 在布局管理器中展示自己
     */
    public void showSelf() {
        ((SearchCardLayoutPanel) getParentPanel()).showPanel(selfName);
    }

    public void showPreviousTab() {
        SearchCardLayoutPanel parentPanel = (SearchCardLayoutPanel) getParentPanel();
        parentPanel.showPanel(parentPanel.getPreviousTab());
    }

    public abstract void setKeyWord(String keyWord);

    public abstract void setSearchMessageOrFileListener(SearchResultItemsAdapter.SearchMessageOrFileListener searchMessageOrFileListener);

}
