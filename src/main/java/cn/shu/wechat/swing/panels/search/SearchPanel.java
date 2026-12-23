package cn.shu.wechat.swing.panels.search;

import cn.shu.wechat.api.ContactsTools;
import cn.shu.wechat.constant.SearchResultType;
import cn.shu.wechat.core.Core;
import cn.shu.wechat.entity.Contacts;
import cn.shu.wechat.entity.Message;
import cn.shu.wechat.entity.SearchResultItem;
import cn.shu.wechat.entity.subtype.app.AppMessage;
import cn.shu.wechat.mapper.MessageMapper;
import cn.shu.wechat.swing.adapter.search.SearchResultItemsAdapter;
import cn.shu.wechat.swing.components.Colors;
import cn.shu.wechat.swing.components.GBC;
import cn.shu.wechat.swing.components.LineIcons;
import cn.shu.wechat.swing.components.RCSearchTextField;
import cn.shu.wechat.swing.panels.ParentAvailablePanel;
import cn.shu.wechat.swing.panels.chat.ChatPanelContainer;
import cn.shu.wechat.utils.CharacterParser;
import cn.shu.wechat.utils.FontUtil;
import cn.shu.wechat.utils.SpringContextHolder;
import lombok.Setter;
import lombok.extern.log4j.Log4j2;
import org.apache.commons.lang3.StringUtils;
import org.apache.commons.text.similarity.LevenshteinDistance;

import javax.swing.*;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import java.awt.*;
import java.awt.event.ItemEvent;
import java.awt.event.KeyAdapter;
import java.awt.event.KeyEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.geom.RoundRectangle2D;
import java.util.List;
import java.util.Timer;
import java.util.*;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.stream.Collectors;

/**
 * Created by 舒新胜 on 17-5-29.
 * 主要包括搜索框组件 、搜索处理逻辑以及调用相应SearchResultPanel渲染数据
 */
@Log4j2
public class SearchPanel extends ParentAvailablePanel {
    private RCSearchTextField searchTextField;
    private boolean setSearchMessageOrFileListener = false;
    /**
     * 防抖
     */
    private final SearchDebounce debounce = new SearchDebounce(100);
    private SwingWorker<Object, Object> swingWorker;


    private final AtomicInteger searchVer = new AtomicInteger();

    /**
     * 展示搜索结果的Panel
     */
    private final SearchResultPanel searchResultPanel;

    private final LevenshteinDistance levenshtein = new LevenshteinDistance();

    /**
     * 每页加载的结果数量
     */
    private static final int PAGE_SIZE = 20;

    /**
     * 当前搜索结果来源，滚动到底部时按类型取下一页
     */
    private enum SearchMode {
        CONTACTS, MESSAGE, FILE
    }

    private volatile SearchMode currentMode = SearchMode.CONTACTS;

    /**
     * 当前搜索关键词
     */
    private volatile String currentKeyWord;

    /**
     * 联系人搜索剩余的匹配结果（内存中已排序），滚动到底部时逐页追加
     */
    private volatile List<SearchResultItem> contactResultRemainder = new ArrayList<>();

    /**
     * 消息搜索结果当前已加载到的页码
     */
    private int messagePage;

    /**
     * 文件搜索结果当前已加载到的页码
     */
    private int filePage;

    /**
     * 已应用到界面的搜索版本，用于丢弃过期的“加载更多”结果
     */
    private volatile int activeVersion;

    /**
     * 待搜索列表
     */
    @Setter
    private Collection<Contacts> searchList;

    /**
     * 是否展示“只搜索当前联系人消息”开关
     */
    private final boolean roomFilterSupported;

    /**
     * “只搜索当前联系人消息”开关，选中时消息搜索结果限定在当前打开的聊天联系人内
     */
    private JToggleButton roomFilterButton;

    public SearchPanel(JPanel parent, SearchResultPanel searchResultPanel, Collection<Contacts> searchList) {
        this(parent, searchResultPanel, searchList, false);
    }

    public SearchPanel(JPanel parent, SearchResultPanel searchResultPanel, Collection<Contacts> searchList,
                       boolean roomFilterSupported) {
        super(parent);
        this.searchResultPanel = searchResultPanel;
        this.searchList = searchList;
        this.roomFilterSupported = roomFilterSupported;
        initComponent();
        initView();
        setListeners();
        initSearchMessageOrFileListener();
        searchResultPanel.setLoadMoreListener(this::loadMore);
    }

    private void initComponent() {
        searchTextField = new RCSearchTextField();
        searchTextField.setFont(FontUtil.getDefaultFont(16));
        searchTextField.setForeground(Colors.DARK);
        if (roomFilterSupported) {
            roomFilterButton = new RoomFilterButton();
        }
    }

    private void initView() {
        this.setBackground(Colors.LEFT_WINDOW_BACKGROUND);
        this.setLayout(new GridBagLayout());
        this.add(searchTextField, new GBC(0, 0)
                .setFill(GBC.HORIZONTAL)
                .setWeight(1, 1)
                .setInsets(10, 15, 10, roomFilterSupported ? 8 : 15)
        );
        if (roomFilterButton != null) {
            this.add(roomFilterButton, new GBC(1, 0)
                    .setAnchor(GBC.CENTER)
                    .setFill(GBC.NONE)
                    .setWeight(0, 0)
                    .setInsets(10, 0, 10, 15)
            );
        }
    }

    /**
     * 开启后消息搜索结果只包含当前打开的聊天联系人的消息
     */
    private boolean isRoomFilterOn() {
        return roomFilterButton != null && roomFilterButton.isSelected();
    }

    /**
     * 当前打开的聊天联系人的会话标识，与聊天记录查询一致：UserName、备注名、昵称
     *
     * @return 没有打开的聊天时返回 null
     */
    private RoomScope currentRoomScope() {
        String roomId = ChatPanelContainer.getCurrRoomId();
        if (StringUtils.isEmpty(roomId)) {
            return null;
        }
        Contacts contacts = Core.getMemberMap().get(roomId);
        return new RoomScope(roomId,
                ContactsTools.getContactRemarkNameByUserName(contacts),
                ContactsTools.getContactNickNameByUserName(contacts));
    }

    /**
     * 限定搜索的会话标识
     */
    private record RoomScope(String userName, String remarkName, String nickName) {
    }

    /**
     * 搜索范围开关：选中时只搜索当前聊天联系人内的消息
     */
    private class RoomFilterButton extends JToggleButton {
        private static final int ARC = 12;
        private static final int ICON_SIZE = 18;
        private boolean hover;

        RoomFilterButton() {
            super(LineIcons.contacts(ICON_SIZE));
            setSelectedIcon(LineIcons.contactsActive(ICON_SIZE));
            setToolTipText("只搜索当前联系人内的消息");
            setOpaque(false);
            setContentAreaFilled(false);
            setBorderPainted(false);
            setFocusPainted(false);
            setBorder(BorderFactory.createEmptyBorder());
            setCursor(new Cursor(Cursor.HAND_CURSOR));
            int size = ICON_SIZE + 8;
            setPreferredSize(new Dimension(size, size));
            addMouseListener(new MouseAdapter() {
                @Override
                public void mouseEntered(MouseEvent e) {
                    hover = true;
                    repaint();
                }

                @Override
                public void mouseExited(MouseEvent e) {
                    hover = false;
                    repaint();
                }
            });
            addItemListener(e -> {
                if (e.getStateChange() == ItemEvent.SELECTED || e.getStateChange() == ItemEvent.DESELECTED) {
                    // 切换搜索范围后按当前关键词重新搜索
                    search();
                }
            });
        }

        @Override
        protected void paintComponent(Graphics g) {
            Color background = null;
            if (isSelected()) {
                background = new Color(Colors.MAIN_COLOR.getRed(), Colors.MAIN_COLOR.getGreen(),
                        Colors.MAIN_COLOR.getBlue(), 34);
            } else if (hover) {
                background = new Color(Colors.DARK.getRed(), Colors.DARK.getGreen(),
                        Colors.DARK.getBlue(), 18);
            }
            if (background != null) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(background);
                g2.fill(new RoundRectangle2D.Float(0, 0, getWidth(), getHeight(), ARC, ARC));
                g2.dispose();
            }
            super.paintComponent(g);
        }
    }


    /**
     * 添加搜索框事件
     */
    private void setListeners() {
        searchTextField.getDocument().addDocumentListener(new DocumentListener() {
            @Override
            public void insertUpdate(DocumentEvent e) {
                search();
            }

            @Override
            public void removeUpdate(DocumentEvent e) {
               search();
            }

            @Override
            public void changedUpdate(DocumentEvent e) {
            }
        });

        searchTextField.addKeyListener(new KeyAdapter() {
            @Override
            public void keyPressed(KeyEvent e) {

                if (e.getKeyCode() == KeyEvent.VK_ESCAPE) {
                    // ESC清除已输入内容
                    clearSearchText();
                }else if (e.getKeyCode() == KeyEvent.VK_ENTER) {
                    //回车搜索
                    search();
                }
                super.keyTyped(e);
            }

            @Override
            public void keyTyped(KeyEvent e) {
               /* if (searchTextField.getText().length() > 8) {
                    e.consume();
                }*/
            }
        });

    }
    private void search() {
        search(searchTextField.getText());
    }
    /**
     * 搜索
     */
    private void search(String keyword) {

        if (StringUtils.isEmpty(keyword)) {
            // 搜索版本递增，使正在执行的搜索任务失效，避免清空后旧结果回填
            searchVer.incrementAndGet();
            currentKeyWord = null;
            currentMode = SearchMode.CONTACTS;
            contactResultRemainder = new ArrayList<>();
            messagePage = 0;
            filePage = 0;
            searchResultPanel.showPreviousTab();
            searchResultPanel.setData(new ArrayList<>());
            searchResultPanel.notifyDataSetChanged(false);
            return;
        }
        //展示搜索结果panel
        searchResultPanel.showSelf();
        if (swingWorker != null && !swingWorker.isDone()) {
            log.info("正在取消上一个搜索任务");
            // 请求中断
            swingWorker.cancel(true);
        }
        //当前搜索版本
        final int currentVersion = searchVer.incrementAndGet();
        if (isRoomFilterOn()) {
            // 只搜索当前联系人的消息，不再做联系人匹配
            searchRoomMessages(keyword, currentVersion);
            return;
        }
        swingWorker = new SwingWorker<>() {
            private List<SearchResultItem> data = new ArrayList<>();

            @Override
            protected Object doInBackground() throws Exception {
                if (outdatedVersionAndInterrupted(currentVersion)) {
                    return null;
                }
                data.addFirst(new SearchResultItem("searchAndListMessage", "搜索 \"" + keyword + "\" 相关消息", SearchResultType.SEARCH_MESSAGE));
                data.addFirst(new SearchResultItem("searchFile", "搜索 \"" + keyword + "\" 相关文件", SearchResultType.SEARCH_FILE));
                // 联系人一次性完成匹配与排序，首屏只渲染第一页，其余结果滚动到底部时逐页追加
                List<SearchResultItem> matched = searchContacts(keyword, currentVersion);
                int initialCount = Math.min(PAGE_SIZE, matched.size());
                data.addAll(matched.subList(0, initialCount));
                contactResultRemainder = new ArrayList<>(matched.subList(initialCount, matched.size()));

                if (outdatedVersionAndInterrupted(currentVersion)) {
                    return null;
                }

                return null;
            }

            @Override
            protected void done() {
                if (outdatedVersionAndInterrupted(currentVersion)) {
                    return;
                }
                currentKeyWord = keyword;
                currentMode = SearchMode.CONTACTS;
                activeVersion = currentVersion;
                //渲染搜索结果Panel
                searchResultPanel.setData(data);
                searchResultPanel.setKeyWord(keyword);
                searchResultPanel.notifyDataSetChanged(false);
                searchResultPanel.setHasMore(!contactResultRemainder.isEmpty());
                searchResultPanel.getTipLabel().setVisible(false);
                data.clear();
            }
        };
        //延迟调用 防抖
        debounce.debounce(swingWorker);
    }

    /**
     * 只搜索当前打开的聊天联系人的消息
     *
     * @param keyword 关键词
     * @param version 搜索版本
     */
    private void searchRoomMessages(String keyword, int version) {
        currentKeyWord = keyword;
        currentMode = SearchMode.MESSAGE;
        messagePage = 0;
        // 与联系人搜索共用防抖，避免逐字触发数据库查询
        debounce.debounce(() -> loadMessagePage(version, true));
    }

    /**
     * 清空搜索文本
     */
    public void clearSearchText() {
        searchTextField.setText("");
    }


    /**
     * 注册消息、文件搜索入口的点击回调，只需注册一次
     */
    private void initSearchMessageOrFileListener() {
        if (setSearchMessageOrFileListener) {
            return;
        }
        // 查找消息、文件
        searchResultPanel.setSearchMessageOrFileListener(new SearchResultItemsAdapter.SearchMessageOrFileListener() {
            @Override
            public void onSearchMessage() {
                searchAndListMessage(searchTextField.getText());
            }

            @Override
            public void onSearchFile() {
                searchAndListFile(searchTextField.getText());
            }

            @Override
            public void onSearchContacts() {
                search();
            }

        });

        setSearchMessageOrFileListener = true;
    }

    /**
     * 加载更多搜索结果：按当前结果类型从对应数据源取下一页
     */
    private void loadMore() {
        int version = activeVersion;
        if (StringUtils.isEmpty(currentKeyWord) || version != searchVer.get()) {
            searchResultPanel.onLoadMoreFinished();
            return;
        }
        switch (currentMode) {
            case CONTACTS -> appendContactsPage();
            case MESSAGE -> loadMessagePage(version, false);
            case FILE -> loadFilePage(version, false);
        }
    }

    /**
     * 追加联系人搜索的下一页（结果已在首次搜索时排好序，直接截取）
     */
    private void appendContactsPage() {
        List<SearchResultItem> remainder = contactResultRemainder;
        int count = Math.min(PAGE_SIZE, remainder.size());
        if (count <= 0) {
            searchResultPanel.setHasMore(false);
            searchResultPanel.onLoadMoreFinished();
            return;
        }
        List<SearchResultItem> page = new ArrayList<>(remainder.subList(0, count));
        remainder.subList(0, count).clear();
        searchResultPanel.appendData(page, !remainder.isEmpty());
    }

    /**
     * 搜索并展示消息，首次加载第一页，滚动到底部时继续加载后续页
     *
     * @param key 关键词
     */
    private void searchAndListMessage(String key) {
        currentKeyWord = key;
        currentMode = SearchMode.MESSAGE;
        messagePage = 0;
        loadMessagePage(searchVer.get(), true);
    }

    /**
     * 加载一页消息搜索结果
     *
     * @param version   搜索版本，版本变化则丢弃本次结果
     * @param firstPage 是否为首屏（首屏会带上结果类型切换入口）
     */
    private void loadMessagePage(int version, boolean firstPage) {
        String key = currentKeyWord;
        int page = ++messagePage;
        int offset = (page - 1) * PAGE_SIZE;
        // 开启搜索范围开关时，只取当前打开的聊天联系人的消息
        final boolean roomFiltered = isRoomFilterOn();
        final RoomScope roomScope = roomFiltered ? currentRoomScope() : null;
        // 会话判断与聊天记录查询保持一致：roomId、备注名、昵称联合判断
        final String userName = roomScope == null ? null : roomScope.userName();
        final String remarkName = roomScope == null ? null : roomScope.remarkName();
        final String nickName = roomScope == null ? null : roomScope.nickName();
        new SwingWorker<List<SearchResultItem>, Object>() {
            @Override
            protected List<SearchResultItem> doInBackground() {
                if (roomFiltered && StringUtils.isEmpty(userName)) {
                    // 没有打开的聊天，限定搜索时无结果
                    return new ArrayList<>();
                }
                MessageMapper messageMapper = SpringContextHolder.getBean(MessageMapper.class);
                List<Message> messages = messageMapper.searchMessageByKey(key, userName, remarkName,
                        nickName, offset, PAGE_SIZE);
                List<SearchResultItem> items = new ArrayList<>();
                for (Message msg : messages) {
                    SearchResultItem item = new SearchResultItem(msg.getId(), msg.getPlaintext(), SearchResultType.MESSAGE);
                    item.setDateTime(msg.getMessageTime());
                    item.setSender(msg.getFromNickname().equals(Core.getNickName()) ? msg.getToRemarkname() : msg.getFromRemarkname());
                    if (StringUtils.isEmpty(item.getSender())) {
                        item.setSender(msg.getFromNickname().equals(Core.getNickName()) ? msg.getToNickname() : msg.getFromNickname());
                    }
                    item.setTag(msg.getFromNickname().equals(Core.getNickName()) ? msg.getToUsername() : msg.getFromUsername());
                    item.setKey(key);
                    items.add(item);
                }
                return items;
            }

            @Override
            protected void done() {
                List<SearchResultItem> items;
                try {
                    items = get();
                } catch (Exception e) {
                    log.error("搜索消息失败：{}", e.getMessage(), e);
                    items = new ArrayList<>();
                }
                if (version != searchVer.get() || currentMode != SearchMode.MESSAGE || page != messagePage) {
                    return;
                }
                boolean hasMore = items.size() >= PAGE_SIZE;
                if (firstPage) {
                    // 限定在单个联系人内搜索时只保留文件搜索入口，联系人搜索入口会被限定范围覆盖
                    if (!roomFiltered) {
                        items.addFirst(new SearchResultItem("searchContacts", "搜索 \"" + key + "\" 联系人", SearchResultType.SEARCH_CONTACTS));
                    }
                    items.addFirst(new SearchResultItem("searchFile", "搜索 \"" + key + "\" 相关文件", SearchResultType.SEARCH_FILE));
                    activeVersion = version;
                    //渲染搜索结果Panel
                    searchResultPanel.setData(items);
                    searchResultPanel.setKeyWord(key);
                    searchResultPanel.notifyDataSetChanged(false);
                    searchResultPanel.setHasMore(hasMore);
                    searchResultPanel.getTipLabel().setVisible(false);
                } else {
                    searchResultPanel.appendData(items, hasMore);
                }
            }
        }.execute();
    }

    /**
     * 搜索并展示文件，首次加载第一页，滚动到底部时继续加载后续页
     *
     * @param key 搜索关键字
     */
    private void searchAndListFile(String key) {
        currentKeyWord = key;
        currentMode = SearchMode.FILE;
        filePage = 0;
        loadFilePage(searchVer.get(), true);
    }

    /**
     * 加载一页文件搜索结果
     *
     * @param version   搜索版本，版本变化则丢弃本次结果
     * @param firstPage 是否为首屏（首屏会带上结果类型切换入口）
     */
    private void loadFilePage(int version, boolean firstPage) {
        String key = currentKeyWord;
        int page = ++filePage;
        int offset = (page - 1) * PAGE_SIZE;
        // 开启搜索范围开关时，只取当前打开的聊天联系人的文件
        final boolean roomFiltered = isRoomFilterOn();
        final RoomScope roomScope = roomFiltered ? currentRoomScope() : null;
        // 会话判断与聊天记录查询保持一致：roomId、备注名、昵称联合判断
        final String userName = roomScope == null ? null : roomScope.userName();
        final String remarkName = roomScope == null ? null : roomScope.remarkName();
        final String nickName = roomScope == null ? null : roomScope.nickName();
        new SwingWorker<List<SearchResultItem>, Object>() {
            @Override
            protected List<SearchResultItem> doInBackground() {
                if (roomFiltered && StringUtils.isEmpty(userName)) {
                    // 没有打开的聊天，限定搜索时无结果
                    return new ArrayList<>();
                }
                MessageMapper messageMapper = SpringContextHolder.getBean(MessageMapper.class);
                List<Message> messages = messageMapper.searchFileByName(key, userName, remarkName,
                        nickName, offset, PAGE_SIZE);
                return new ArrayList<>(messages.stream()
                        .map(message -> new SearchResultItem(key, message.getPlaintext(),
                                SearchResultType.FILE,
                                message.getCreateTime(),
                                message instanceof AppMessage ? ((AppMessage) message).getFilePath() : null))
                        .collect(Collectors.toList()));
            }

            @Override
            protected void done() {
                List<SearchResultItem> items;
                try {
                    items = get();
                } catch (Exception e) {
                    log.error("搜索文件失败：{}", e.getMessage(), e);
                    items = new ArrayList<>();
                }
                if (version != searchVer.get() || currentMode != SearchMode.FILE || page != filePage) {
                    return;
                }
                boolean hasMore = items.size() >= PAGE_SIZE;
                if (firstPage) {
                    // 限定在单个联系人内搜索时只保留消息搜索入口，联系人搜索入口会被限定范围覆盖
                    items.addFirst(new SearchResultItem("searchAndListMessage", "搜索 \"" + key + "\" 相关消息", SearchResultType.SEARCH_MESSAGE));
                    if (!roomFiltered) {
                        items.addFirst(new SearchResultItem("searchContacts", "搜索 \"" + key + "\" 联系人", SearchResultType.SEARCH_CONTACTS));
                    }
                    activeVersion = version;
                    //渲染搜索结果Panel
                    searchResultPanel.setData(items);
                    searchResultPanel.setKeyWord(key);
                    searchResultPanel.notifyDataSetChanged(false);
                    searchResultPanel.setHasMore(hasMore);
                    searchResultPanel.getTipLabel().setVisible(false);
                } else {
                    searchResultPanel.appendData(items, hasMore);
                }
            }
        }.execute();
    }

    /**
     * 搜索通讯录
     * @param keyWord 关键词
     * @param version 搜索版本 本次搜索未完成时另一次搜索开始，此时通过版本号终止本次搜索
     * @return 全部匹配的联系人结果，已按匹配度倒序排列
     */
    private List<SearchResultItem> searchContacts(String keyWord, int version) {
        ;
        String keyWordLower = keyWord.toLowerCase();
        String keyWordPinyin = toPinyin(keyWord).toLowerCase();
        String keyWordInitial = toInitial(keyWord).toUpperCase();
        //initial都是大写  quanping都是小写
        List<SearchResultItem> results = searchList.stream()
                .takeWhile(contact -> !outdatedVersionAndInterrupted(version))
                .map(contact -> {
                    try {
                        int score = 0;
                        String matchField = null;

                        String remarkName = contact.getRemarkname();
                        String nickname = contact.getNickname();
                        String displayname = contact.getDisplayname();
                        if (StringUtils.isEmpty(contact.getPyinitial())){
                            contact.setPyinitial(toInitial(contact.getNickname()).toUpperCase());
                        }
                        if (StringUtils.isEmpty(contact.getPyquanpin())){
                            contact.setPyquanpin(toPinyin(contact.getNickname()).toLowerCase());
                        }
                        // 拼音/首字母匹配
                        if (StringUtils.isNotEmpty(contact.getPyinitial()) && contact.getPyinitial().contains(keyWordInitial)) {
                            score += 1;
                            matchField = nickname;
                        }
                        if (StringUtils.isNotEmpty(contact.getPyquanpin()) && contact.getPyquanpin().contains(keyWordPinyin)) {
                            score += 2;
                            matchField = nickname;
                        }



                        // 备注名拼音匹配
                        if (StringUtils.isNotEmpty(remarkName)) {
                            if (StringUtils.isEmpty(contact.getRemarkpyinitial())){
                                contact.setRemarkpyinitial(toInitial(contact.getRemarkname()).toUpperCase());
                            }
                            if (StringUtils.isEmpty(contact.getRemarkpyquanpin())){
                                contact.setRemarkpyquanpin(toPinyin(contact.getRemarkname()).toLowerCase());
                            }

                            if (contact.getRemarkpyquanpin().contains(keyWordPinyin)) {
                                score += 3;
                                matchField = remarkName;
                            }
                            if (contact.getRemarkpyinitial().contains(keyWordInitial)) {
                                score += 2;
                                matchField = remarkName;
                            }
                            if (remarkName.toLowerCase().contains(keyWordLower)) {
                                score += 3;
                                matchField = remarkName;
                            }
                        }

                        // 原始字段包含关键词
                        if (StringUtils.isNotEmpty(displayname) && displayname.toLowerCase().contains(keyWordLower)) {
                            score += 1;
                            matchField = displayname;
                        }
                        if (StringUtils.isNotEmpty(nickname) && nickname.toLowerCase().contains(keyWordLower)) {
                            score += 2;
                            matchField = nickname;
                        }


                        // 无匹配则返回 null
                        if (score == 0) return null;

                        if (StringUtils.isNotEmpty(remarkName)){
                            matchField = remarkName;
                        }else if (StringUtils.isNotEmpty(displayname)){
                            matchField = displayname;
                        }else if (StringUtils.isNotEmpty(nickname)){
                            matchField = nickname;
                        }


                        // 构建结果项
                        SearchResultItem item = new SearchResultItem();
                        item.setType(SearchResultType.CONTACTS.CODE);
                        item.setId(contact.getUsername());
                        item.setTag(contact.getUsername());
                        item.setName(matchField);
                        item.setScore(score);
                        return item;
                    } catch (Exception e) {
                        log.error("搜索联系人异常：{}", e.getMessage(), e);
                        return null;
                    }
                })
                .filter(Objects::nonNull)
                .sorted(Comparator.comparingInt(SearchResultItem::getScore).reversed())
                .toList();

        return results;
    }
    /**
     * 判断版本号是否过时以及线程是否终止
     *
     * @param version 当前版本号
     * @return
     */
    private boolean outdatedVersionAndInterrupted(int version) {
        if (version != searchVer.get()) {
            log.warn("版本号不对，终止，{}！={}", version, searchVer.get());
            return true;
        }
        if (swingWorker.isCancelled()) {
            log.warn("线程被Cancelled");
            return true;
        }
        if (Thread.currentThread().isInterrupted()) {
            //这个好像不生效
            log.warn("线程被Interrupted");
            return true;
        }
        return false;
    }


    public static class SearchDebounce {
        private final int delayMs;
        private Timer timer;

        public SearchDebounce(int delayMs) {
            this.delayMs = delayMs;
        }

        /**
         * 每次调用都会重置定时器，延迟 delayMs 后执行 task
         */
        public synchronized <T, V> void debounce(SwingWorker<T, V> task) {
            debounce((Runnable) task::execute);
        }

        /**
         * 每次调用都会重置定时器，延迟 delayMs 后执行 task
         */
        public synchronized void debounce(Runnable task) {
            if (timer != null) {
                timer.cancel();
            }
            timer = new Timer();
            timer.schedule(new TimerTask() {
                @Override
                public void run() {
                    task.run();
                }
            }, delayMs);
        }
    }

    /**
     * 转换字符串为拼音全拼，非汉字保持原样（用TinyPinyin）
     */
    private String toPinyin(String input) {
        return CharacterParser.getSelling(input).toLowerCase();
    }

    /**
     * 转换字符串为拼音首字母简写
     */
    private String toInitial(String input) {
        StringBuilder sb = new StringBuilder();
        for (char c : input.toCharArray()) {
            if (Character.isWhitespace(c)) continue;
            if (c >= 'a' && c <= 'z') {
                sb.append(c);
            } else {
                String p = CharacterParser.getSelling(String.valueOf(c));
                if (!p.isEmpty()) sb.append(p.charAt(0));
                else sb.append(c);
            }
        }
        return sb.toString().toLowerCase();
    }

    /**
     * 计算联系人与关键字之间的匹配得分。
     *
     * @param contact        联系人对象
     * @param keyWordLower   小写的原始关键字
     * @param keyWordPinyin  关键字的拼音全拼
     * @param keyWordInitial 关键字的拼音首字母
     * @return 匹配得分，数值越高匹配度越高
     */
    private int calculateScore(Contacts contact, String keyWordLower, String keyWordPinyin, String keyWordInitial) {
        int maxScore = 0;

        List<FieldData> fields = List.of(
                new FieldData(contact.getRemarkname(), contact.getRemarkpyquanpin(), contact.getRemarkpyinitial(), 30),
                new FieldData(contact.getNickname(), contact.getPyquanpin(), contact.getPyquanpin(), 20),
                new FieldData(contact.getDisplayname(), contact.getPyquanpin(), contact.getPyquanpin(), 10)
        );

        for (FieldData fieldData : fields) {
            String field = fieldData.text;
            String pinyin = fieldData.pinyin;
            String initial = fieldData.initial;

            if (StringUtils.isEmpty(field)) continue;

            int score = 0;
            String fieldLower = field.toLowerCase();

            // === 1. 原文匹配 ===
            if (fieldLower.equals(keyWordLower)) {
                score = 100;
            } else if (fieldLower.startsWith(keyWordLower)) {
                score = 80;
            } else if (fieldLower.contains(keyWordLower)) {
                score = 60;
            }

            // === 2. 拼音全拼匹配 ===
            if (StringUtils.isNotEmpty(pinyin)) {
                String pinyinLower = pinyin.toLowerCase();
                if (pinyinLower.equals(keyWordPinyin)) {
                    score = Math.max(score, 70);
                } else if (pinyinLower.startsWith(keyWordPinyin)) {
                    score = Math.max(score, 50);
                } else if (pinyinLower.contains(keyWordPinyin)) {
                    score = Math.max(score, 40);
                }
            }

            // === 3. 拼音首字母简拼匹配 ===
            if (StringUtils.isNotEmpty(initial)) {
                String initialLower = initial.toLowerCase();
                if (initialLower.equals(keyWordInitial)) {
                    score = Math.max(score, 60);
                } else if (initialLower.startsWith(keyWordInitial)) {
                    score = Math.max(score, 45);
                } else if (initialLower.contains(keyWordInitial)) {
                    score = Math.max(score, 35);
                }
            }

            // === 4. 编辑距离模糊匹配（英文名常见）===
            int distance = levenshtein.apply(keyWordLower, fieldLower);
            if (distance >= 0 && distance <= 2) {
                int fuzzyScore = 30 - distance * 10;
                score = Math.max(score, fuzzyScore);
            }

            // === 5. 字段权重加成 ===
            score += fieldData.weight;

            maxScore = Math.max(maxScore, score);
        }

        return maxScore;
    }

    private static class FieldData {
        final String text;     // 原始文本字段
        final String pinyin;   // 全拼，如 zhangsan
        final String initial;  // 拼音首字母，如 zs
        final int weight;      // 字段权重

        public FieldData(String text, String pinyin, String initial, int weight) {
            this.text = text;
            this.pinyin = pinyin;
            this.initial = initial;
            this.weight = weight;
        }
    }

}
