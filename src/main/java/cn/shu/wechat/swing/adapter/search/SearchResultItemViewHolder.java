package cn.shu.wechat.swing.adapter.search;

import cn.shu.wechat.swing.adapter.ListItemViewHolder;

/**
 * 搜索结果条目的公共基类。
 * 行高、左右内边距、行背景与悬浮态统一由 {@link ListItemViewHolder} 提供，与会话列表保持一致。
 *
 * @author 舒新胜
 */
public class SearchResultItemViewHolder extends ListItemViewHolder {
    protected SearchResultItemsAdapter.SearchResultItemAbstractMouseListener mouseListener;

}