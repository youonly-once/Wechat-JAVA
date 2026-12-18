package cn.shu.wechat.swing.panels.left.tabcontent;

import cn.shu.wechat.api.MessageTools;
import cn.shu.wechat.core.Core;
import cn.shu.wechat.entity.Contacts;
import cn.shu.wechat.entity.RoomItem;
import cn.shu.wechat.swing.adapter.room.RoomItemViewHolder;
import cn.shu.wechat.swing.adapter.room.RoomItemsAdapter;
import cn.shu.wechat.swing.components.Colors;
import cn.shu.wechat.swing.components.GBC;
import cn.shu.wechat.swing.components.RCListView;
import cn.shu.wechat.swing.frames.MainFrame;
import cn.shu.wechat.swing.panels.ParentAvailablePanel;
import cn.shu.wechat.swing.panels.chat.ChatPanelContainer;
import cn.shu.wechat.swing.panels.left.TabOperationPanel;
import cn.shu.wechat.utils.ExecutorServiceUtil;
import lombok.Getter;
import lombok.extern.log4j.Log4j2;

import javax.swing.*;
import java.awt.*;
import java.io.IOException;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;

/**
 * 左侧聊天列表
 * Created by 舒新胜 on 17-5-30.
 */
@Log4j2
public class RoomsPanel extends ParentAvailablePanel {
    @Getter
    private static RoomsPanel context;

    /**
     * 聊天列表视图数据
     */
    private RCListView<RoomItemViewHolder, RoomItemsAdapter> roomItemsListView;

    /**
     * 当前聊天列表
     */
    @Getter
    private final List<RoomItem> roomItemList = new ArrayList<>();


    public RoomsPanel(JPanel parent) {
        super(parent);
        context = this;

        initComponents();
        initView();
        initData();
    }


    public void updateUnreadTotalCount() {
        int count = 0;
        for (RoomItem item : roomItemList) {
            count += item.getUnreadCount();
        }
        updateUnreadTotalCount(count);
    }

    public void updateUnreadTotalCount(int count) {
        if (count > 0) {
            TabOperationPanel.getContext().getChatLabel().setCornerText(String.valueOf(count));
        }else{
            TabOperationPanel.getContext().getChatLabel().setCornerText(null);
            MainFrame.getContext().setTrayFlashing(false);
        }
        TabOperationPanel.getContext().repaint();

    }

    private void initComponents() {
        roomItemsListView = new RCListView<>();
        roomItemsListView.getVerticalScrollBar().setUnitIncrement(RoomItemViewHolder.HEIGHT / 3);
        roomItemsListView.setScrollBarColor(Colors.SCROLL_BAR_TRACK_LIGHT, Colors.WINDOW_BACKGROUND);
    }

    private void initView() {
        setLayout(new GridBagLayout());
        this.setBackground(Colors.LEFT_WINDOW_BACKGROUND);
        roomItemsListView.setBackground(Colors.LEFT_WINDOW_BACKGROUND);
        // 视口与内容面板统一用会话项底色，否则条目少时下方空白会露出视口默认灰(240)
        roomItemsListView.getViewport().setBackground(Colors.LEFT_WINDOW_BACKGROUND);
        roomItemsListView.setContentPanelBackground(Colors.LEFT_WINDOW_BACKGROUND);
        add(roomItemsListView, new GBC(0, 0).setFill(GBC.BOTH).setWeight(1, 1));
        roomItemsListView.setAdapter(new RoomItemsAdapter(roomItemList));
    }

    private void initData() {


    }

    /**
     * 进入房间
     *
     * @param roomId 房间id
     */
    public void enterRoom(String roomId) {
        //进入房间后 "有人@我"标识消失
        for (RoomItem roomItem : roomItemList) {
            if (roomItem.getRoomId().equals(roomId)) {
                roomItem.setBeforeAtMe(false);
                break;
            }
        }
        //切换显示层
        ChatPanelContainer.getContext().createAndShow(roomId);
        //更新聊天列表未读数量
        hasRead(roomId);

        //发送消息已读通知
        ExecutorServiceUtil.getGlobalExecutorService().execute(() -> {
            try {
                MessageTools.sendStatusNotify(roomId);
            } catch (IOException | InterruptedException e) {
                log.error(e.getMessage(), e);
            }
        });
    }
    /**
     * 添加房间
     * @param roomId 房间id
     * @param newReadCount 新消息数量
     * @param latestMsg 最近的一条消息
     * @param hasNewMsg 是否有未读消息 ，当房间为免打扰房间时newReadCount不计数，此时通过hasNewMsg判断
     */
    private void addRoomFirst(String roomId, String latestMsg, int newReadCount, Boolean hasNewMsg, boolean atMe) {
        Contacts contacts = Core.getMemberMap().get(roomId);
        RoomItem roomItem = new RoomItem(contacts, latestMsg, newReadCount, hasNewMsg);
        roomItem.setCurrentAtMe(atMe);
        roomItem.setBeforeAtMe(atMe);
        if (atMe){
            roomItem.setBeforeAtMe(true);
        }
        addRoomFirst(roomItem);
    }
    /**
     * 添加房间
     *
     * @param roomId 联系人ID
     */
    public void addRoomFirst(String roomId) {
        addRoomFirst(roomId, "", 0, false, false);
    }
    /**
     * 添加房间
     * @param item 房间Item
     */
    private void addRoomFirst(RoomItem item) {
        roomItemList.addFirst(item);
        //首项局部插入：仅创建并绑定新条目插入视图头部，不做整表重建
        //(整表重建会重绑全部会话并为每个会话派发一次头像加载任务)
        RoomItemsAdapter adapter = roomItemsListView.getAdapter();
        RoomItemViewHolder holder = adapter.createViewHolder();

        roomItemsListView.notifyItemInserted(holder, 0);
        roomItemsListView.scrollToPosition(0);
    }

    public boolean addVisibleType(Contacts.ContactsType type) {
        return roomItemsListView.getAdapter().getVisibleTypes().add(type);
    }
    public void clearVisibleType() {
        roomItemsListView.getAdapter().getVisibleTypes().clear();
    }
    public boolean removeVisibleType(Contacts.ContactsType type) {
        return roomItemsListView.getAdapter().getVisibleTypes().remove(type);
    }

    public void setVisibleByType() {
        for (int i = 0; i < roomItemsListView.getContentPanel().getComponents().length; i++) {
            Component component = roomItemsListView.getContentPanel().getComponent(i);
            if (component instanceof RoomItemViewHolder holder) {
                RoomItem roomItem = roomItemList.get(i);
                Contacts contacts = Core.getMemberMap().get(roomItem.getRoomId());
                if (contacts != null && roomItemsListView.getAdapter().getVisibleTypes().contains(contacts.getType())) {
                    holder.setVisible(true);
                }else{
                    holder.setVisible(false);
                }
            }
        }
        roomItemsListView.getContentPanel().revalidate();
        roomItemsListView.getContentPanel().repaint();
        roomItemsListView.scrollToPosition(0);
    }

    /**
     * 添加房间
     * @param roomId 房间id
     * @param newReadCount 新消息数量
     * @param latestMsg 最近的一条消息
     * @param isMute 是否免打扰
     * @param hasNewMsg 是否有未读消息 ，当房间为免打扰房间时newReadCount不计数，此时通过hasNewMsg判断
     */
    public void addRoomOrUpdateRoom(String roomId, String latestMsg, int newReadCount, Boolean isMute, boolean hasNewMsg, boolean atMe) {

        //更新聊天列表
        Set<String> recentContacts = Core.getRecentContacts();
        if (recentContacts.add(roomId)) {
            //添加新房间并制定
            addRoomFirst(roomId, latestMsg, newReadCount, hasNewMsg, atMe);
        } else {
            //更新消息 置顶
            updateRoomItem(roomId, newReadCount, latestMsg, LocalDateTime.now(), isMute, hasNewMsg, atMe);
        }
    }


    /**
     * 批量添加房间
     * @param items 房间列表
     */
    public void addRoom(List<RoomItem> items) {
        roomItemList.addAll(items);
        roomItemsListView.notifyItemAppend(roomItemsListView.getContentPanel().getComponentCount(), items.size());
    }


    /**
     * 重绘整个列表
     */
    public void notifyDataSetChanged(boolean keepSize) {
        initData();
        roomItemsListView.notifyDataSetChanged(keepSize);
    }


    /**
     * 删除房间
     * @param pos 位置
     * @param roomId 房间ID
     */
    public void removeItem(int pos,String roomId){
        if (pos == -1){
            return;
        }
        Core.getRecentContacts().remove(roomId);
        ChatPanelContainer.getContext().removeCard(roomId);
        roomItemsListView.getAdapter().setSelectedViewHolder(null);
        roomItemList.remove(pos);
        roomItemsListView.notifyItemRemoved(pos);

    }

    /**
     * 删除房间
     * @param roomId 房间ID
     */
    public void removeItem(String roomId){
        int pos = -1;
      //  roomItemsListView.notifyDataSetChanged(false);
       // roomItemsListView.scrollToPosition(0);
        for (int i = 0; i < roomItemList.size(); i++) {
            if (roomItemList.get(i).getRoomId() .equals(roomId)){
                pos = i;
                break;
            }

        }
        removeItem(pos,roomId);
    }
    /**
     * 更新房间消息为已读
     *
     * @param roomId  房间id
     */
    public void hasRead(String roomId) {
        if (!SwingUtilities.isEventDispatchThread()) {
            SwingUtilities.invokeLater(() -> updateRoomReadStatus(roomId));
        } else {
            updateRoomReadStatus(roomId);
        }
    }

    private void updateRoomReadStatus(String roomId) {
        int count = 0;
        for (int i = 0; i < roomItemList.size(); i++) {
            RoomItem item = roomItemList.get(i);
            if (item.getRoomId().equals(roomId)) {
                item.setUnreadCount(0);
                item.setHasNewMsg(false);
                roomItemsListView.notifyItemChanged(i);
            }
            count += item.getUnreadCount();
        }
        updateUnreadTotalCount(count);
    }


    /**
     * 更新指定房间信息
     *
     * @param roomId       房间id
     * @param newReadCount 新消息数量
     * @param lastMsg      最近的一条消息
     * @param time         时间
     * @param isMute       是否免打扰
     * @param hasNewMsg    是否有未读消息 ，当房间为免打扰房间时newReadCount不计数，此时通过hasNewMsg判断
     */
    public void updateRoomItem(String roomId, int newReadCount, String lastMsg, LocalDateTime time, Boolean isMute, Boolean hasNewMsg) {
        updateRoomItem(roomId, newReadCount, lastMsg, time, isMute, hasNewMsg, false);

    }
    /**
     * 更新指定房间信息
     * @param roomId 房间id
     * @param newReadCount 新消息数量
     * @param lastMsg 最近的一条消息
     * @param time 时间
     * @param isMute 是否免打扰
     * @param hasNewMsg 是否有未读消息 ，当房间为免打扰房间时newReadCount不计数，此时通过hasNewMsg判断
     */
    public void updateRoomItem(String roomId, int newReadCount, String lastMsg, LocalDateTime time, Boolean isMute, Boolean hasNewMsg,boolean atMe) {
        if (roomId == null || roomId.isEmpty()) {
          //  notifyDataSetChanged(true);
            return;
        }

        for (int i = 0; i < roomItemList.size(); i++) {
            RoomItem item = roomItemList.get(i);
            if (item.getRoomId().equals(roomId)) {
                //找到对应房间
                if (isMute != null) {
                    item.setMute(isMute);
                }
                if (lastMsg != null) {
                    item.setLastMessage(lastMsg);
                }
                if (time != null) {
                    item.setLocalDateTime(time);
                }
                 if (newReadCount>0) {
                    item.setUnreadCount(item.getUnreadCount() + newReadCount);
                }
                 if(hasNewMsg!=null){
                     item.setHasNewMsg(hasNewMsg);
                 }
                 item.setCurrentAtMe(atMe);
                if (atMe ) {
                    item.setBeforeAtMe(true);
                }
                //最新消息移到首行
                if (i != 0) {
                    roomItemList.addFirst(roomItemList.remove(i));
                    //局部更新：仅将该会话的组件移动到首位并刷新其内容，
                    //避免 notifyDataSetChanged 式的整表重建（每条消息都重绑全部会话并派发N个头像任务）
                    roomItemsListView.notifyItemMoved(i, 0);
                    roomItemsListView.notifyItemChanged(0);
                } else {
                    //当前消息位于首行，则无需重绘整个列表
                    roomItemsListView.notifyItemChanged(0);
                }
                return;
            }
        }

    }

    /**
     * 激活指定的房间
     *
     * @param position 房间的位置
     */
    public void activeItem(int position) {
        RoomItemViewHolder holder = (RoomItemViewHolder) roomItemsListView.getItem(position);
        setItemBackground(holder, Colors.SCROLL_BAR_TRACK_LIGHT);
        RoomItemsAdapter adapter = (RoomItemsAdapter) (roomItemsListView.getAdapter());
        adapter.setSelectedViewHolder(holder);
        //改变其它项的背景颜色未激活
        for (int i = 0; i < roomItemsListView.getItems().size(); i++) {
            if (i == position) {
                continue;
            }
            holder = (RoomItemViewHolder) roomItemsListView.getItem(i);
            setItemBackground(holder, Colors.WINDOW_BACKGROUND);
        }
        scrollToPosition(position*RoomItemViewHolder.HEIGHT);
    }

    /**
     * 激活指定的房间
     *
     * @param name 房间ID
     */
    public void activeItem(String name) {
        for (int i = 0; i < roomItemList.size(); i++) {
            RoomItem roomItem = roomItemList.get(i);
            if (roomItem.getRoomId().equals(name)) {
                activeItem(i);
                return;
            }
        }

    }


    /**
     * 设置房间的背影色
     *
     * @param holder 房间
     * @param color 背景色
     */
    private void setItemBackground(RoomItemViewHolder holder, Color color) {
        holder.setBackground(color);
    }

    public void scrollPoint(int point){
        roomItemsListView.getVerticalScrollBar().setValue(point);
    }

    public void scrollToPosition(int point){
        roomItemsListView.scrollToPosition(point);
    }

}
