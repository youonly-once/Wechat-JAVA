package cn.shu.wechat.swing.panels.search;

import cn.shu.wechat.entity.SearchResultItem;
import cn.shu.wechat.swing.adapter.search.SearchResultItemsAdapter;
import cn.shu.wechat.swing.components.Colors;
import cn.shu.wechat.swing.components.GBC;
import cn.shu.wechat.swing.components.RCListView;
import lombok.Getter;

import javax.swing.*;
import java.awt.*;
import java.util.ArrayList;
import java.util.List;

/**
 * 搜索结果列表
 * Created by 舒新胜 on 17-6-21.
 */
public class ContactsSearchResultPanel extends SearchResultPanel {

    private final SearchResultItemsAdapter searchResultItemsAdapter;

    private RCListView resultItemsListView;
    private List<SearchResultItem> searchResultItems = new ArrayList<>();
    @Getter
    private JLabel tipLabel;

    public ContactsSearchResultPanel(JPanel parent, String selfName) {
        super(parent, selfName);

        initComponents();
        initView();
        searchResultItemsAdapter = new SearchResultItemsAdapter(searchResultItems);
        resultItemsListView.setAdapter(searchResultItemsAdapter);
    }

    private void initComponents() {
        resultItemsListView = new RCListView();
        this.setBackground(Colors.LEFT_WINDOW_BACKGROUND);

        tipLabel = new JLabel("无搜索结果");
        tipLabel.setHorizontalAlignment(SwingConstants.CENTER);
        tipLabel.setForeground(Colors.DARK);
        tipLabel.setVisible(false);
    }

    private void initView() {
        setLayout(new GridBagLayout());
        resultItemsListView.setContentPanelBackground(Colors.LEFT_WINDOW_BACKGROUND);
        // 视口同样用列表底色，条目不足以铺满时下方空白不会露出默认灰
        resultItemsListView.setBackground(Colors.LEFT_WINDOW_BACKGROUND);
        resultItemsListView.getViewport().setBackground(Colors.LEFT_WINDOW_BACKGROUND);
        // 滚动到底部时动态加载下一页
        resultItemsListView.setScrollListener((currValue, maxValue) -> {
            int visibleAmount = resultItemsListView.getVerticalScrollBar().getVisibleAmount();
            if (currValue + visibleAmount + resultItemsListView.getVerticalScrollBar().getUnitIncrement() >= maxValue) {
                requestLoadMore();
            }
        });
        add(tipLabel, new GBC(0, 0).setFill(GBC.BOTH).setWeight(1, 1).setInsets(10, 0, 0, 0));
        add(resultItemsListView, new GBC(0, 1).setFill(GBC.BOTH).setWeight(1, 1000));
    }


    public void setData(List<SearchResultItem> data) {
        searchResultItems.clear();
        searchResultItems.addAll(data);
        resetLoadMoreState();
    }

    /**
     * 追加一页搜索结果，仅渲染新增的条目，不重建已有条目
     */
    @Override
    public void appendData(List<SearchResultItem> data, boolean hasMore) {
        if (data != null && !data.isEmpty()) {
            int start = searchResultItems.size();
            searchResultItems.addAll(data);
            resultItemsListView.notifyItemAppend(start, data.size());
        }
        setHasMore(hasMore);
        onLoadMoreFinished();
    }

    /**
     * 重绘整个列表
     */
    public void notifyDataSetChanged(boolean keepSize) {

        resultItemsListView.notifyDataSetChanged(keepSize);
        // 新的搜索结果从顶部开始展示，避免沿用上一次的滚动位置误触发加载更多
        resultItemsListView.getVerticalScrollBar().setValue(0);
    }

    public void setKeyWord(String keyWord) {
        this.searchResultItemsAdapter.setKeyWord(keyWord);
    }

    public void setSearchMessageOrFileListener(SearchResultItemsAdapter.SearchMessageOrFileListener searchMessageOrFileListener) {
        if (this.searchResultItemsAdapter == null) {
            throw new RuntimeException("请先设置adapter!");
        }

        this.searchResultItemsAdapter.setSearchMessageOrFileListener(searchMessageOrFileListener);
    }


}
