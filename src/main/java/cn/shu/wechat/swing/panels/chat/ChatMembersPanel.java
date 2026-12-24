package cn.shu.wechat.swing.panels.chat;

import cn.shu.wechat.api.ContactsTools;
import cn.shu.wechat.constant.DownloadType;
import cn.shu.wechat.core.Core;
import cn.shu.wechat.entity.Contacts;
import cn.shu.wechat.entity.SelectUserData;
import cn.shu.wechat.swing.adapter.room.RoomMembersAdapter;
import cn.shu.wechat.swing.adapter.room.RoomMembersItemViewHolder;
import cn.shu.wechat.swing.components.Colors;
import cn.shu.wechat.swing.components.GBC;
import cn.shu.wechat.swing.components.RCButton;
import cn.shu.wechat.swing.components.RCListView;
import cn.shu.wechat.swing.components.RCSearchTextField;
import cn.shu.wechat.swing.frames.AddOrRemoveMemberDialog;
import cn.shu.wechat.swing.frames.MainFrame;
import cn.shu.wechat.swing.panels.ParentAvailablePanel;
import cn.shu.wechat.task.DownloadManager;
import cn.shu.wechat.task.DownloadTask;
import cn.shu.wechat.utils.CharacterParser;
import cn.shu.wechat.utils.ExecutorServiceUtil;
import cn.shu.wechat.utils.FontUtil;
import lombok.extern.log4j.Log4j2;
import org.apache.commons.collections4.CollectionUtils;
import org.apache.commons.lang3.StringUtils;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.border.MatteBorder;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import java.awt.*;
import java.awt.event.ComponentAdapter;
import java.awt.event.ComponentEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Created by 舒新胜 on 07/06/2017.
 */
@Log4j2
public class ChatMembersPanel extends ParentAvailablePanel {
    /**
     * 成员区顶部内边距
     */
    private static final int PADDING_TOP = 10;
    /**
     * 成员区底部内边距
     */
    private static final int PADDING_BOTTOM = 8;
    /**
     * 成员区左右内边距
     */
    private static final int PADDING_HORIZONTAL = 10;
    /**
     * 头像格子与底部操作区之间的间距
     */
    private static final int GRID_BOTTOM_GAP = 4;
    /**
     * 底部操作区高度
     */
    private static final int OPERATION_PANEL_HEIGHT = 46;
    /**
     * 成员区最多展示的行数，超出后通过纵向滚动查看
     */
    private static final int MAX_VISIBLE_ROWS = 2;
    /**
     * 搜索栏高度
     */
    private static final int SEARCH_ROW_HEIGHT = 32;
    /**
     * 搜索输入框宽度
     */
    private static final int SEARCH_FIELD_WIDTH = 240;
    /**
     * 搜索栏与成员格子之间的间距
     */
    private static final int SEARCH_GAP = 8;
    /**
     * 输入停顿多久后执行过滤，避免每次按键都重建成员视图
     */
    private static final int SEARCH_DELAY = 200;

    /**
     * list
     */
    private final RCListView<RoomMembersItemViewHolder, RoomMembersAdapter> listView = new RCListView<>();
    /**
     * 操作面板
     */
    private final JPanel operationPanel = new JPanel();
    /**
     * 退群按钮
     */
    private JButton leaveButton;
    /**
     * 群成员
     */
    private final List<Contacts> members = new ArrayList<>();
    /**
     * 当前搜索条件下实际展示的成员（含"添加成员"/"删除成员"操作项）
     */
    private final List<Contacts> displayMembers = new ArrayList<>();
    /**
     * 搜索栏：输入框 + 结果计数
     */
    private final JPanel searchPanel = new JPanel();
    private final RCSearchTextField searchField = new RCSearchTextField();
    private final JLabel countLabel = new JLabel();
    /**
     * 成员昵称的拼音全拼与首字母缓存，key 为成员 UserName，避免每次输入都重新转换
     */
    private final Map<String, String> pinyinCache = new HashMap<>();
    private final Map<String, String> initialCache = new HashMap<>();
    private Timer searchTimer;

    /**
     * 房间ID
     */
    private final String roomId;
    /**
     *
     */
    private RoomMembersAdapter adapter;
    /**
     * 添加或移除群聊面板
     */
    private AddOrRemoveMemberDialog addOrRemoveMemberDialog;

    /**
     * 同一时间只能一个线程更新成员信息
     */
    private volatile boolean isUpdatingUI = false;

    public static final int initialCount = 20;

    private final AtomicInteger loadedCount = new AtomicInteger(0);


    public ChatMembersPanel(JPanel parent, String roomId) {
        super(parent);
        this.roomId = roomId;
        initComponents();
        initView();
        setListeners();
    }

    private void initComponents() {
        setBackground(Colors.LEFT_WINDOW_BACKGROUND);
        // 只保留底部分隔线，去掉四周描边：展开后是一条通栏成员条，而不是一个突兀的方块
        setBorder(new MatteBorder(0, 0, 1, 0, Colors.LIGHT_GRAY));
        setVisible(false);

        listView.setBorder(null);
        listView.getViewport().setBackground(Colors.LEFT_WINDOW_BACKGROUND);
        listView.setScrollBarColor(Colors.SCROLL_BAR_THUMB, Colors.LEFT_WINDOW_BACKGROUND);
        listView.setContentPanelBackground(Colors.LEFT_WINDOW_BACKGROUND);
        // 头像按固定格子宽度左对齐排列，宽度变化时自动换行
        listView.getContentPanel().setLayout(new MemberGridLayout());
        listView.setHorizontalScrollBarPolicy(JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
        listView.setVerticalScrollBarPolicy(JScrollPane.VERTICAL_SCROLLBAR_AS_NEEDED);
        // 面板宽度变化时重新计算列数与需要的行数
        listView.addComponentListener(new ComponentAdapter() {
            @Override
            public void componentResized(ComponentEvent e) {
                updatePanelHeight();
            }
        });
        //滑轮滚动逐步加载
        listView.setScrollListener((currValue, maxValue) -> {
            int visibleAmount = listView.getVerticalScrollBar().getVisibleAmount();

            int count = initialCount;
            if (loadedCount.get() + count >= displayMembers.size()) {
                count = displayMembers.size() - loadedCount.get();
            }
            if (count <= 0) {
                return;
            }
            //到底了
            if (currValue + visibleAmount + listView.getVerticalScrollBar().getUnitIncrement() >= maxValue) {
                listView.notifyItemAppend(loadedCount.getAndAdd(count), count);
                // 追加后按已渲染成员数刷新内容高度，否则滚动区长度和实际组件数量对不上
                updatePanelHeight();
                listView.getVerticalScrollBar().setValue(currValue - 50);
            }


        });
        operationPanel.setPreferredSize(new Dimension(0, OPERATION_PANEL_HEIGHT));
        operationPanel.setBackground(Colors.LEFT_WINDOW_BACKGROUND);
        operationPanel.setLayout(new FlowLayout(FlowLayout.CENTER, 0, 4));

        leaveButton = new RCButton("退出群聊", Colors.WINDOW_BACKGROUND_LIGHT, Colors.WINDOW_BACKGROUND, Colors.SCROLL_BAR_TRACK_LIGHT);
        leaveButton.setForeground(Colors.RED);
        leaveButton.setFont(FontUtil.getDefaultFont(14));
        leaveButton.setPreferredSize(new Dimension(96, 30));

        initSearchBar();
    }

    /**
     * 搜索栏：左侧输入框按昵称过滤成员，右侧显示当前匹配人数。
     */
    private void initSearchBar() {
        searchField.setFont(FontUtil.getDefaultFont(14));
        searchField.setForeground(Colors.DARK);
        // 收紧输入框内边距，压到与一行头像协调的高度
        searchField.setBorder(new EmptyBorder(5, 12, 5, 12));
        searchField.setPreferredSize(new Dimension(SEARCH_FIELD_WIDTH, SEARCH_ROW_HEIGHT - 2));
        // 最小尺寸与首选尺寸一致：父容器尺寸比首选少 1px 时 GridBagLayout 会改用最小尺寸排版，
        // 只设首选宽度会让输入框被压成两三个字符宽
        searchField.setMinimumSize(new Dimension(SEARCH_FIELD_WIDTH, SEARCH_ROW_HEIGHT - 2));
        searchField.setToolTipText("搜索群成员，支持昵称、备注和拼音");
        // 回车立即过滤，不必等待输入停顿
        searchField.addActionListener(e -> {
            if (searchTimer != null) {
                searchTimer.stop();
            }
            applyFilter();
        });
        searchField.getDocument().addDocumentListener(new DocumentListener() {
            @Override
            public void insertUpdate(DocumentEvent e) {
                scheduleFilter();
            }

            @Override
            public void removeUpdate(DocumentEvent e) {
                scheduleFilter();
            }

            @Override
            public void changedUpdate(DocumentEvent e) {
                scheduleFilter();
            }
        });

        countLabel.setFont(FontUtil.getDefaultFont(13));
        countLabel.setForeground(Colors.TEXT_SECONDARY);
        countLabel.setHorizontalAlignment(SwingConstants.RIGHT);

        searchPanel.setOpaque(false);
        searchPanel.setLayout(new GridBagLayout());
        searchPanel.setPreferredSize(new Dimension(0, SEARCH_ROW_HEIGHT));
        searchPanel.setMinimumSize(new Dimension(SEARCH_FIELD_WIDTH, SEARCH_ROW_HEIGHT));
        searchPanel.add(searchField, new GBC(0, 0).setFill(GBC.NONE).setWeight(0, 1).setAnchor(GBC.WEST));
        searchPanel.add(countLabel, new GBC(1, 0).setFill(GBC.NONE).setWeight(1, 1).setAnchor(GBC.EAST));

        searchTimer = new Timer(SEARCH_DELAY, e -> applyFilter());
        searchTimer.setRepeats(false);
    }

    /**
     * 输入过程中延迟过滤，避免每个按键都重建一次成员视图
     */
    private void scheduleFilter() {
        if (searchTimer == null) {
            return;
        }
        searchTimer.restart();
    }

    /**
     * 按搜索关键词过滤群成员并刷新成员条。
     * 关键词为空时展示全部成员和"添加/删除成员"操作项；搜索时只展示匹配的成员。
     */
    private void applyFilter() {
        String keyword = searchField.getText().trim().toLowerCase();
        displayMembers.clear();
        if (keyword.isEmpty()) {
            displayMembers.addAll(members);
        } else {
            String pinyinKeyword = toPinyin(keyword);
            String initialKeyword = toInitial(keyword);
            for (Contacts contact : members) {
                if (isActionItem(contact)) {
                    continue;
                }
                if (matches(contact, keyword, pinyinKeyword, initialKeyword)) {
                    displayMembers.add(contact);
                }
            }
        }
        updateCountLabel(keyword.isEmpty());
        resetMemberViews();
        updatePanelHeight();
    }

    private void updateCountLabel(boolean showTotal) {
        if (showTotal) {
            int count = 0;
            for (Contacts contact : displayMembers) {
                if (!isActionItem(contact)) {
                    count++;
                }
            }
            countLabel.setText("共 " + count + " 人");
        } else if (displayMembers.isEmpty()) {
            countLabel.setText("没有匹配的成员");
        } else {
            countLabel.setText("找到 " + displayMembers.size() + " 人");
        }
    }

    private static boolean isActionItem(Contacts contact) {
        String name = contact.getDisplayname();
        return RoomMembersAdapter.ACTION_ADD_MEMBER.equals(name)
                || RoomMembersAdapter.ACTION_REMOVE_MEMBER.equals(name);
    }

    /**
     * 昵称、备注或拼音命中关键词即视为匹配，支持输入字母搜索中文昵称
     */
    private boolean matches(Contacts contact, String keyword, String pinyinKeyword, String initialKeyword) {
        String userName = contact.getUsername();
        String displayName = ContactsTools.getMemberDisplayNameOfGroup(contact, userName);
        if (displayName.toLowerCase().contains(keyword)) {
            return true;
        }
        if (StringUtils.isNotEmpty(contact.getNickname())
                && contact.getNickname().toLowerCase().contains(keyword)) {
            return true;
        }
        if (StringUtils.isNotEmpty(contact.getRemarkname())
                && contact.getRemarkname().toLowerCase().contains(keyword)) {
            return true;
        }
        if (StringUtils.isEmpty(userName)) {
            return false;
        }
        String pinyin = pinyinCache.computeIfAbsent(userName, key -> toPinyin(displayName));
        if (!pinyinKeyword.isEmpty() && pinyin.contains(pinyinKeyword)) {
            return true;
        }
        String initial = initialCache.computeIfAbsent(userName, key -> toInitial(displayName));
        return !initialKeyword.isEmpty() && initial.contains(initialKeyword);
    }

    /**
     * 转换成拼音全拼，非汉字保持原样
     */
    private static String toPinyin(String input) {
        return CharacterParser.getSelling(input).toLowerCase();
    }

    /**
     * 转换成拼音首字母简写
     */
    private static String toInitial(String input) {
        StringBuilder sb = new StringBuilder();
        for (char c : input.toCharArray()) {
            if (Character.isWhitespace(c)) {
                continue;
            }
            if (c >= 'a' && c <= 'z') {
                sb.append(c);
            } else {
                String p = CharacterParser.getSelling(String.valueOf(c));
                if (!p.isEmpty()) {
                    sb.append(p.charAt(0));
                } else {
                    sb.append(c);
                }
            }
        }
        return sb.toString().toLowerCase();
    }

    /**
     * 按当前宽度计算列数与可见行数，刷新成员条高度。
     * 成员条占满聊天区宽度，成员按格子逐行铺开，超过 {@link #MAX_VISIBLE_ROWS} 行的部分滚动查看。
     */
    private void updatePanelHeight() {
        int contentWidth = listView.getViewport().getWidth();
        if (contentWidth <= 0) {
            contentWidth = Math.max(0, getWidth() - 2 * PADDING_HORIZONTAL);
        }
        int columns = MemberGridLayout.columnsFor(contentWidth);
        int visibleRows = Math.min(MAX_VISIBLE_ROWS,
                Math.max(1, (displayMembers.size() + columns - 1) / columns));
        // 内容高度只按已渲染的成员计算，否则滚到未追加的区域会是一片空白
        int renderedCount = Math.min(loadedCount.get(), displayMembers.size());
        int contentRows = Math.max(1, (renderedCount + columns - 1) / columns);
        if (renderedCount < displayMembers.size()) {
            // 还有未渲染的成员时至少多留一行，保证滚动条可用、能触发后续追加
            contentRows = Math.max(contentRows, visibleRows + 1);
        }

        int gridHeight = visibleRows * RoomMembersItemViewHolder.CELL_HEIGHT
                + (visibleRows - 1) * MemberGridLayout.V_GAP;
        int contentHeight = contentRows * RoomMembersItemViewHolder.CELL_HEIGHT
                + (contentRows - 1) * MemberGridLayout.V_GAP;
        // 边框也占高度，漏算会让总高度比各行首选高度少 1px。
        // GridBagLayout 一旦发现放不下就会整体改用最小尺寸排版，搜索框会被压扁成几十像素宽
        Insets borderInsets = getInsets();
        int totalHeight = PADDING_TOP + SEARCH_ROW_HEIGHT + SEARCH_GAP + gridHeight
                + GRID_BOTTOM_GAP + OPERATION_PANEL_HEIGHT + PADDING_BOTTOM
                + borderInsets.top + borderInsets.bottom;

        // 内容面板按实际行数撑开，视口只显示有限行，多出的部分滚动查看
        listView.getContentPanel().setPreferredSize(new Dimension(contentWidth, contentHeight));
        if (getMaximumSize().height == totalHeight) {
            return;
        }
        listView.setPreferredSize(new Dimension(0, gridHeight));
        setPreferredSize(new Dimension(0, totalHeight));
        setMaximumSize(new Dimension(Integer.MAX_VALUE, totalHeight));
        revalidate();
        if (getParent() != null) {
            getParent().revalidate();
            getParent().repaint();
        }
    }
    private void initView() {
        operationPanel.add(leaveButton);

        setLayout(new GridBagLayout());
        add(searchPanel, new GBC(0, 0).setFill(GBC.HORIZONTAL).setWeight(1, 0)
                .setInsets(PADDING_TOP, PADDING_HORIZONTAL, SEARCH_GAP, PADDING_HORIZONTAL));
        add(listView, new GBC(0, 1).setFill(GBC.BOTH).setWeight(1, 1000).setInsets(0, PADDING_HORIZONTAL, GRID_BOTTOM_GAP, PADDING_HORIZONTAL));
        add(operationPanel, new GBC(0, 2).setFill(GBC.BOTH).setWeight(1, 1).setInsets(0, 0, PADDING_BOTTOM, 0));
        adapter = new RoomMembersAdapter(displayMembers);
        listView.setAdapter(adapter);
    }

    private void loadGroupMemberFromServer() {
        if (isUpdatingUI) {
            log.warn("正在加载群成员，请勿重新加载！");
            return;
        }
        isUpdatingUI = true;
        ExecutorServiceUtil.getGlobalExecutorService().submit(() -> {
            try {
                DownloadTask<Void> objectDownloadTask = new DownloadTask<>();
                objectDownloadTask.setType(DownloadType.GetBatchContacts);
                objectDownloadTask.setGroupName(roomId);
                DownloadManager.submitAwait(objectDownloadTask);
                List<Contacts> memberlist = Core.getMemberMap().get(roomId).getMemberlist();
                processGroupExtra(memberlist);
                SwingUtilities.invokeLater(this::updateUi);
            } catch (Exception e) {
                log.error(e.getMessage(), e);
            }finally {
                isUpdatingUI = false;
            }

        });
    }

    private void processGroupExtra(List<Contacts> memberlist) {
        members.clear();
        // 成员刷新后拼音缓存失效，避免沿用旧昵称的拼音
        pinyinCache.clear();
        initialCache.clear();
        members.addAll(memberlist);

        for (Contacts contacts : members) {
            contacts.setGroupName(roomId);
        }
        members.sort((o1, o2) -> {
            if (Core.getMemberMap().containsKey(o1.getUsername()) || Core.getMemberMap().containsKey(o2.getUsername())) {
                if (Core.getMemberMap().containsKey(o1.getUsername()) && Core.getMemberMap().containsKey(o2.getUsername())) {
                    return ContactsTools.getContactDisplayNameByUserName(o2).compareTo(ContactsTools.getContactDisplayNameByUserName(o1));
                }
                if (Core.getMemberMap().containsKey(o1.getUsername())){
                    return -1;
                }
                if (Core.getMemberMap().containsKey(o2.getUsername())){
                    return 1;
                }
            }else {
                return ContactsTools.getContactDisplayNameByUserName(o2).compareTo(ContactsTools.getContactDisplayNameByUserName(o1));
            }
            return 0;
        });

        members.add(Contacts.builder().displayname(RoomMembersAdapter.ACTION_ADD_MEMBER).build());

        if (isRoomCreator()) {
            if (members.size() > 1) {
                members.add(Contacts.builder().displayname(RoomMembersAdapter.ACTION_REMOVE_MEMBER).build());
            }
        }
    }

    /**
     * 设置成员面板显示状态
     *
     * @param aFlag {TRUE}显示
     */
    public void setVisibleAndUpdateUI(boolean aFlag) {
        this.setVisible(aFlag);
        if (!aFlag) {
            //关闭
            return;
        }
        leaveButton.setVisible(ContactsTools.isRoomContact(roomId));
        setLeaveButtonVisibility(true);
        // 单独聊天，成员两人
        List<Contacts> memberlist = Core.getMemberMap().get(roomId).getMemberlist();
        if (CollectionUtils.isEmpty(memberlist)) {
                loadGroupMemberFromServer();
        } else {
                processGroupExtra(memberlist);
                updateUi();
        }


    }
    private void updateUi() {
        applyFilter();

        if (isRoomCreator()) {
            leaveButton.setText("解散群聊");
        } else {
            leaveButton.setText("退出群聊");
        }
    }

    /**
     * 重建成员视图：先渲染首批成员，剩余成员在滚动到底部时继续追加。
     * 群成员刷新后必须先清空旧视图，否则列表会停留在上一次的成员上。
     */
    private void resetMemberViews() {
        loadedCount.set(0);
        listView.getContentPanel().removeAll();
        // 成员列表重建后回到顶部，避免沿用上一次的滚动位置露出未追加的空白区域
        listView.getVerticalScrollBar().setValue(0);
        int count = Math.min(initialCount, displayMembers.size());
        if (count > 0) {
            listView.notifyItemAppend(0, count);
            loadedCount.set(count);
        }
        listView.getContentPanel().revalidate();
        listView.getContentPanel().repaint();
    }



    /**
     * 判断当前用户是否是房间创建者
     *
     * @return 是否为群主
     */
    private boolean isRoomCreator() {
        Contacts contacts = Core.getMemberMap().get(roomId);
        if (contacts == null || contacts.getIsowner() == null) {
            return false;
        }
        //1群主 0成员
        return contacts.getIsowner() == 1;
    }


    public void setLeaveButtonVisibility(boolean visible) {
        operationPanel.setVisible(visible);
    }

    private void setListeners() {
        adapter.setAddMemberButtonMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                selectAndAddRoomMember();
                super.mouseClicked(e);
            }
        });

        adapter.setRemoveMemberButtonMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                selectAndRemoveRoomMember();
                super.mouseClicked(e);
            }
        });

        leaveButton.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                if (isRoomCreator()) {
                    int ret = JOptionPane.showConfirmDialog(MainFrame.getContext(), "确认解散群聊？", "确认解散群聊", JOptionPane.YES_NO_OPTION);
                    if (ret == JOptionPane.YES_OPTION) {
                        deleteChannelOrGroup(roomId);
                    }
                } else {
                    int ret = JOptionPane.showConfirmDialog(MainFrame.getContext(), "退出群聊，并从聊天列表中删除该群聊", "确认退出群聊", JOptionPane.YES_NO_OPTION);
                    if (ret == JOptionPane.YES_OPTION) {
                        leaveChannelOrGroup(roomId);
                    }
                }
                super.mouseClicked(e);
            }
        });
    }


    /**
     * 选择并添加群成员
     */
    private void selectAndAddRoomMember() {
        // List<ContactsUser> contactsUsers = null;// contactsUserService.findAll();
        List<SelectUserData> selectUsers = new ArrayList<>();

//        for (ContactsUser contactsUser : contactsUsers) {
//            if (!members.contains(contactsUser.getUsername())) {
//                selectUsers.add(new SelectUserData(contactsUser.getUsername(),
//                        ContactsTools.getContactDisplayNameByUserName(contactsUser.getUsername()),false));
//            }
//        }
        addOrRemoveMemberDialog = new AddOrRemoveMemberDialog(MainFrame.getContext(), true, selectUsers);
        addOrRemoveMemberDialog.getOkButton().setText("添加");
        addOrRemoveMemberDialog.getOkButton().addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                if (((JButton) e.getSource()).isEnabled()) {
                    ((JButton) e.getSource()).setEnabled(false);
                    List<SelectUserData> selectedUsers = addOrRemoveMemberDialog.getSelectedUser();
                    String[] userArr = new String[selectedUsers.size()];
                    for (int i = 0; i < selectedUsers.size(); i++) {
                        userArr[i] = selectedUsers.get(i).getUserName();
                    }

                    inviteOrKick(userArr, "invite");
                }
                super.mouseClicked(e);
            }
        });
        addOrRemoveMemberDialog.setVisible(true);
    }

    /**
     * 选择并移除群成员
     */
    private void selectAndRemoveRoomMember() {
        List<SelectUserData> userDataList = new ArrayList<>();
        //TODO
   /*     for (String member : members)
        {
            if (member.equals(room.getCreatorName()) || member.equals("添加成员") || member.equals("删除成员"))
            {
                continue;
            }
            userDataList.add(new SelectUserData(member, false));
        }*/

        addOrRemoveMemberDialog = new AddOrRemoveMemberDialog(MainFrame.getContext(), true, userDataList);
        addOrRemoveMemberDialog.getOkButton().setText("移除");
        addOrRemoveMemberDialog.getOkButton().addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                if (((JButton) e.getSource()).isEnabled()) {
                    ((JButton) e.getSource()).setEnabled(false);
                    List<SelectUserData> selectedUsers = addOrRemoveMemberDialog.getSelectedUser();
                    String[] userArr = new String[selectedUsers.size()];
                    for (int i = 0; i < selectedUsers.size(); i++) {
                        userArr[i] = selectedUsers.get(i).getUserName();
                    }

                    inviteOrKick(userArr, "kick");
                }

                super.mouseClicked(e);
            }
        });
        addOrRemoveMemberDialog.setVisible(true);
    }


    private void inviteOrKick(final String[] usernames, String type) {
        // TODO: 添加或删除成员
        JOptionPane.showMessageDialog(null, usernames, type, JOptionPane.INFORMATION_MESSAGE);
    }

    /**
     * 删除Channel或Group
     *
     * @param roomId
     */
    private void deleteChannelOrGroup(String roomId) {
        JOptionPane.showMessageDialog(null, "删除群聊：" + roomId, "删除群聊", JOptionPane.INFORMATION_MESSAGE);
    }

    /**
     * 退出Channel或Group
     *
     * @param roomId
     */
    private void leaveChannelOrGroup(final String roomId) {
        JOptionPane.showMessageDialog(null, "退出群聊：" + roomId, "退出群聊", JOptionPane.INFORMATION_MESSAGE);
    }

    /**
     * 更新群成员头像
     *
     * @param pos   联系人位置
     * @param image 联系人头像
     */
    public void updateAvatar(int pos, ImageIcon image) {
        Contacts contacts = displayMembers.get(pos);
        contacts.setAvatarIcon(image);
        listView.notifyItemChanged(pos);
    }

    /**
     * 群成员条布局：按固定格子尺寸从左到右排列，一行放不下时自动换行。
     * 格子尺寸固定，避免出现头像被拉伸裁切、昵称被挤成省略号的问题。
     */
    private static final class MemberGridLayout implements LayoutManager {
        /**
         * 格子之间的水平间距
         */
        private static final int H_GAP = 8;
        /**
         * 行间距
         */
        private static final int V_GAP = 8;

        /**
         * 按可用宽度计算一行能放下的格子数
         */
        private static int columnsFor(int width) {
            if (width <= 0) {
                return 1;
            }
            return Math.max(1, (width + H_GAP) / (RoomMembersItemViewHolder.CELL_WIDTH + H_GAP));
        }

        @Override
        public void addLayoutComponent(String name, Component comp) {
        }

        @Override
        public void removeLayoutComponent(Component comp) {
        }

        @Override
        public Dimension preferredLayoutSize(Container parent) {
            int width = parent.getWidth() > 0 ? parent.getWidth() : RoomMembersItemViewHolder.CELL_WIDTH;
            int columns = columnsFor(width);
            int rows = (parent.getComponentCount() + columns - 1) / columns;
            int height = rows * RoomMembersItemViewHolder.CELL_HEIGHT + Math.max(0, rows - 1) * V_GAP;
            return new Dimension(width, height);
        }

        @Override
        public Dimension minimumLayoutSize(Container parent) {
            return new Dimension(RoomMembersItemViewHolder.CELL_WIDTH, RoomMembersItemViewHolder.CELL_HEIGHT);
        }

        @Override
        public void layoutContainer(Container parent) {
            int columns = columnsFor(parent.getWidth());
            for (int i = 0; i < parent.getComponentCount(); i++) {
                int row = i / columns;
                int column = i % columns;
                parent.getComponent(i).setBounds(
                        column * (RoomMembersItemViewHolder.CELL_WIDTH + H_GAP),
                        row * (RoomMembersItemViewHolder.CELL_HEIGHT + V_GAP),
                        RoomMembersItemViewHolder.CELL_WIDTH,
                        RoomMembersItemViewHolder.CELL_HEIGHT);
            }
        }
    }
}
