package cn.shu.wechat.swing.panels.chat;

import cn.shu.wechat.api.ContactsTools;
import cn.shu.wechat.core.Core;
import cn.shu.wechat.entity.Contacts;
import cn.shu.wechat.entity.Message;
import cn.shu.wechat.mapper.MessageMapper;
import cn.shu.wechat.swing.adapter.message.BaseMessageViewHolder;
import cn.shu.wechat.swing.adapter.message.MessageAdapter;
import cn.shu.wechat.swing.components.Colors;
import cn.shu.wechat.swing.components.RCListView;
import cn.shu.wechat.swing.panels.ParentAvailablePanel;
import cn.shu.wechat.utils.ExecutorServiceUtil;
import cn.shu.wechat.utils.SpringContextHolder;
import lombok.Getter;
import lombok.extern.log4j.Log4j2;
import org.apache.commons.lang3.StringUtils;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.awt.event.ComponentAdapter;
import java.awt.event.ComponentEvent;
import java.util.ArrayList;
import java.util.List;

/**
 * Created by 舒新胜 on 17-5-30.
 */
@Log4j2
public class ChatMessageViewerPanel extends ParentAvailablePanel {

    /**
     * 消息列最大宽度。
     * 窗口较宽时消息列居中显示，避免气泡贴到窗口两侧。
     */
    private static final int MAX_CONTENT_WIDTH = 860;

    private static final int CONTENT_INSET_LEFT = 6;

    private static final int CONTENT_INSET_RIGHT = 10;

    @Getter
    private RCListView<BaseMessageViewHolder, MessageAdapter> messageListView;

    /**
     * 上一次计算出的左右留白，避免每次尺寸变化都重建边框
     */
    private int lastSideInset = -1;

    private final String roomId;

    private volatile boolean isLoadHis = false;

    private final List<Message> messageItems ;

    private final int PAGE_LENGTH = 10;

    public ChatMessageViewerPanel(JPanel parent,String roomId,List<Message> messageItems) {
        super(parent);
        this.roomId = roomId;
        this.messageItems = messageItems;
        initComponents();
        initView();
        setListeners();
       // loadHistory();
    }

    @Override
    public void addNotify() {
        super.addNotify();

    }

    private void loadHistory() {
        // 当滚动到顶部时，继续拿前面的消息
        if (isLoadHis) {
            return;
        }
        isLoadHis = true;
        ((ChatPanel) ((ChatMessagePanel) ChatMessageViewerPanel.this.getParentPanel()).getParentPanel()).getTitlePanel().showStatusLabel("加载中...");

        ExecutorServiceUtil.getGlobalExecutorService().submit(() -> {
            try {
                MessageMapper mapper = SpringContextHolder.getBean(MessageMapper.class);
                Contacts contacts = Core.getMemberMap().get(roomId);
                if (contacts == null) {
                    resetLoadStateOnEdt();
                    return;
                }
                String remarkName = ContactsTools.getContactRemarkNameByUserName(contacts);
                String nickName = ContactsTools.getContactNickNameByUserName(contacts);
                java.util.List<Message> messageList = mapper.selectByPage(messageItems.size(), PAGE_LENGTH + 1, roomId, remarkName, nickName, null);
                ArrayList<Message> finalMessageList = new ArrayList<>(PAGE_LENGTH);
                int displayCount = Math.min(messageList.size(), PAGE_LENGTH);
                for (int i = 0; i < displayCount; i++) {
                    Message message = messageList.get(i);
                    if (message.getIsSend()) {
                        message.setFromUsername(Core.getUserName());
                        message.setToUsername(roomId);
                        if (ContactsTools.isRoomContact(roomId)) {
                            message.setFromMemberOfGroupUsername(Core.getUserName());
                        }
                    } else {
                        message.setFromUsername(roomId);
                        message.setToUsername(Core.getUserName());
                        if (ContactsTools.isRoomContact(roomId)) {
                            java.util.List<Contacts> members = contacts.getMemberlist();
                            if (StringUtils.isNotEmpty(message.getFromMemberOfGroupUsername())
                                    && Core.getMemberMap().containsKey(message.getFromMemberOfGroupUsername())) {
                                message.setFromMemberOfGroupUsername(Core.getMemberMap().get(message.getFromMemberOfGroupUsername()).getUsername());
                            }else if (members != null && !members.isEmpty()) {
                                ContactsTools.findGroupMember(members, message).ifPresent(member ->
                                        message.setFromMemberOfGroupUsername(member.getUsername())
                                );
                            }
                        }
                    }
                    if (i + 1 < messageList.size()) {
                        message.setPreMessageTime(messageList.get(i + 1).getMessageTime());
                    }
                    finalMessageList.addFirst(message);
                }

                SwingUtilities.invokeLater(() -> {
                    try {
                        if (!finalMessageList.isEmpty()) {
                            messageItems.addAll(0, finalMessageList);
                            messageListView.notifyItemRangeInsertedHead(0, finalMessageList.size());
                        }

                    } finally {
                        isLoadHis = false;
                        ((ChatPanel) ((ChatMessagePanel) ChatMessageViewerPanel.this.getParentPanel()).getParentPanel()).getTitlePanel().hideStatusLabel();
                    }
                });
            } catch (Exception e) {
                log.error(e.getMessage(), e);
                resetLoadStateOnEdt();
            }
        });
    }

    private void resetLoadStateOnEdt() {
        SwingUtilities.invokeLater(() -> {
            isLoadHis = false;
            ((ChatPanel) ((ChatMessagePanel) ChatMessageViewerPanel.this.getParentPanel()).getParentPanel()).getTitlePanel().hideStatusLabel();
        });
    }

    private void setListeners() {
        messageListView.setScrollToTopListener(this::loadHistory);
    }


    private void initComponents() {
        messageListView = new RCListView<>(0, 15);
        messageListView.setScrollBarColor(Colors.WINDOW_BACKGROUND, Colors.WINDOW_BACKGROUND);
        messageListView.setHorizontalScrollBarPolicy(
                JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);

        messageListView.setScrollHiddenOnMouseLeave(messageListView);

    }



    private void initView() {
        this.setLayout(new BorderLayout());
        messageListView.getContentPanel().setBorder(new EmptyBorder(0, CONTENT_INSET_LEFT, 6, CONTENT_INSET_RIGHT));
        add(messageListView, BorderLayout.CENTER);
        messageListView.addComponentListener(new ComponentAdapter() {
            @Override
            public void componentResized(ComponentEvent e) {
                updateContentInsets();
            }
        });
        SwingUtilities.invokeLater(this::updateContentInsets);
    }

    /**
     * 按视口宽度计算消息列两侧留白，实现限宽居中
     */
    private void updateContentInsets() {
        int viewportWidth = messageListView.getViewport().getWidth();
        if (viewportWidth <= 0) {
            return;
        }
        int side = Math.max(0, (viewportWidth - MAX_CONTENT_WIDTH) / 2);
        if (side == lastSideInset) {
            return;
        }
        lastSideInset = side;
        messageListView.getContentPanel().setBorder(new EmptyBorder(0,
                CONTENT_INSET_LEFT + side, 6, CONTENT_INSET_RIGHT + side));
    }

}
