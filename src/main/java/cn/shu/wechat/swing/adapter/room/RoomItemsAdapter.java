package cn.shu.wechat.swing.adapter.room;

import cn.shu.wechat.api.ContactsTools;
import cn.shu.wechat.core.Core;
import cn.shu.wechat.entity.Contacts;
import cn.shu.wechat.entity.RoomItem;
import cn.shu.wechat.swing.adapter.BaseAdapter;
import cn.shu.wechat.swing.components.LineIcons;
import cn.shu.wechat.swing.components.RCMainOperationMenuItemUI;
import cn.shu.wechat.swing.components.RCPopupMenu;
import cn.shu.wechat.swing.listener.AbstractMouseListener;
import cn.shu.wechat.swing.media.HeadLoadingSwingWorker;
import cn.shu.wechat.swing.panels.chat.ChatPanelContainer;
import cn.shu.wechat.swing.panels.left.tabcontent.RoomsPanel;
import cn.shu.wechat.utils.ClipboardUtil;
import cn.shu.wechat.utils.DateUtils;
import cn.shu.wechat.utils.FontUtil;
import cn.shu.wechat.utils.HtmlTextUtil;
import lombok.Getter;
import lombok.Setter;

import javax.swing.*;
import java.awt.*;
import java.awt.event.MouseEvent;
import java.lang.ref.WeakReference;
import java.util.ArrayList;
import java.util.List;

/**
 * @author 舒新胜
 * @date 17-5-30
 */
public class RoomItemsAdapter extends BaseAdapter<RoomItemViewHolder> {
  /**
     * 房间条目
     */
    private final List<RoomItem> roomItems;

    @Getter
    private final List<Contacts.ContactsType> visibleTypes = new ArrayList<>();
    /**
     * 当前选中的viewHolder
     */
    @Setter
    private RoomItemViewHolder selectedViewHolder;

    private final List<RoomItemViewHolder> viewHolders =new ArrayList<>();

    public RoomItemsAdapter(List<RoomItem> roomItems) {
        this.roomItems = roomItems;
        visibleTypes.add(Contacts.ContactsType.ORDINARY_USER);
    }

    @Override
    public int getCount() {
        return roomItems.size();
    }

    @Override
    public RoomItemViewHolder onCreateViewHolder(int viewType,int subViewType,  int position) {
        //避免重复创建
        RoomItemViewHolder roomItemViewHolder;
        if (viewHolders.size() > position){
            //存在
            roomItemViewHolder = viewHolders.get(position);
            if (roomItemViewHolder == null){
                roomItemViewHolder = new RoomItemViewHolder();
                viewHolders.set(position,roomItemViewHolder);
            }
        }else{
            roomItemViewHolder = new RoomItemViewHolder();
            viewHolders.add(position,roomItemViewHolder);
        }
        return roomItemViewHolder;
    }

    /**
     * 首项局部插入专用：创建全新的 ViewHolder 并写入缓存头部，原有缓存项整体后移一位，
     * 使缓存索引与插入首项后的数据索引保持对齐。
     * 不能复用 onCreateViewHolder 的位置缓存——0 号位缓存的是原首项组件，仍挂在视图中，
     * 复用会导致该组件被移位重绑、原首项失去对应视图。
     *
     * @return 全新的、尚未绑定的 ViewHolder
     */
    public RoomItemViewHolder createViewHolder() {
        RoomItemViewHolder roomItemViewHolder = new RoomItemViewHolder();
        viewHolders.add(0, roomItemViewHolder);
        return roomItemViewHolder;
    }

    @Override
    public void onBindViewHolder(RoomItemViewHolder viewHolder, int position) {
        RoomItem roomItem = roomItems.get(position);



        Contacts contacts = Core.getMemberMap().get(roomItem.getRoomId());


        // 会话名与摘要来自接口/数据库，可能残留 HTML 表情片段，绑定到界面时统一净化
        if (contacts != null){
            viewHolder.roomName.setText(HtmlTextUtil.toDisplayText(ContactsTools.getContactDisplayNameByUserName(contacts)));
        }else {
            viewHolder.roomName.setText(HtmlTextUtil.toDisplayText(roomItem.getName()));
        }
        new HeadLoadingSwingWorker(viewHolder.avatar,roomItem.getRoomId()).loadAvatar();

        //如果没有点开房间查看消息 即使新消息来了 也要展示有人@我

        viewHolder.atMe.setVisible(roomItem.isBeforeAtMe());



        // 消息
        viewHolder.brief.setText(HtmlTextUtil.toDisplayText(roomItem.getLastMessage()));
//        if (roomItem.getLastMessage() != null && roomItem.getLastMessage().length() > 15) {
//            viewHolder.brief.setText(roomItem.getLastMessage().substring(0, 15) + "...");
//        } else {
//            viewHolder.brief.setText(roomItem.getLastMessage());
//        }

        // 时间
        if (roomItem.getLocalDateTime() != null) {
            viewHolder.time.setText(DateUtils.diff(roomItem.getLocalDateTime()));
        }
            // 未读消息数
            if (roomItem.getUnreadCount() > 0) {
                //消息免打扰
                if(roomItem.isMute()){
                    viewHolder.mutePoint.setVisible(true);
                    viewHolder.unreadCount.setVisible(false);
                    viewHolder.unreadCount.setText( "");
                }else{
                    viewHolder.mutePoint.setVisible(false);
                    viewHolder.unreadCount.setVisible(true);
                    viewHolder.unreadCount.setText(roomItem.getUnreadCount() + "");
                }

            } else if (roomItem.isHasNewMsg() && roomItem.isMute()){
                viewHolder.mutePoint.setVisible(true);
                viewHolder.unreadCount.setVisible(false);
                viewHolder.unreadCount.setText( "");
            }else{
                viewHolder.unreadCount.setVisible(false);
                viewHolder.mutePoint.setVisible(false);
                viewHolder.unreadCount.setText("");
            }

        // 设置是否激活
        if (roomItem.getRoomId().equals(ChatPanelContainer.getCurrRoomId())) {
            viewHolder.setItemState(RoomItemViewHolder.ItemState.SELECTED);
            selectedViewHolder = viewHolder;
        }else{
            viewHolder.setItemState(RoomItemViewHolder.ItemState.NORMAL);
        }

        //更新鼠标监听器
        if (viewHolder.mouseListener != null){
            viewHolder.mouseListener.setMyHolder(viewHolder);
            viewHolder.mouseListener.setMyRoomId(roomItem.getRoomId());
            viewHolder.mouseListener.setPosition(position);
        }else{
            viewHolder.mouseListener = new RoomItemAbstractMouseListener(viewHolder,roomItem.getRoomId(),position);;
            viewHolder.addMouseListener(viewHolder.mouseListener);
        }
        if (contacts != null && visibleTypes.contains(contacts.getType())) {
            viewHolder.setVisible(true);
        }else{
            viewHolder.setVisible(false);
        }
    }

    class RoomItemJPopupMenu extends RCPopupMenu {
        @Setter
        private int position;
        @Setter
        private String myRoomId;

        public RoomItemJPopupMenu(int position, String roomId) {
            this.position = position;
            this.myRoomId = myRoomId;
            Cursor handCursor = new Cursor(Cursor.HAND_CURSOR);
            JMenuItem delItem = new JMenuItem("删除列表");
            JMenuItem copyNick = new JMenuItem("复制昵称");
            JMenuItem copyRemark = new JMenuItem("复制备注");
            JMenuItem copyUserName = new JMenuItem("复制ID号");
            List.of(delItem, copyNick, copyRemark, copyUserName).forEach(item -> {
                item.setFont(FontUtil.getDefaultFont(16));
                item.setIcon(LineIcons.copy());
                item.setCursor(handCursor);
                item.setIconTextGap(8);
                item.setUI(new RCMainOperationMenuItemUI());
            });
            delItem.setIcon(LineIcons.delete());
            //按 roomId 定位删除，不依赖缓存的位置值：
            //局部移动更新（notifyItemMoved）后未重绑的会话，其监听器中的 position 已过期
            delItem.addActionListener(e -> RoomsPanel.getContext().removeItem(roomId));
            copyNick.addActionListener(e -> ClipboardUtil.copyString(Core.getMemberMap().containsKey(roomId)?Core.getMemberMap().get(roomId).getNickname():""));
            copyRemark.addActionListener(e ->  ClipboardUtil.copyString(Core.getMemberMap().containsKey(roomId)?Core.getMemberMap().get(roomId).getRemarkname():""));
            copyUserName.addActionListener(e ->  ClipboardUtil.copyString(roomId));
            this.add(delItem);
            this.add(copyNick);
            this.add(copyRemark);
            this.add(copyUserName);

        }
    }
    class RoomItemAbstractMouseListener extends AbstractMouseListener{
        private WeakReference<RoomItemJPopupMenu> jPopupMenu;

        @Setter
        private  int position;
        @Setter
        private RoomItemViewHolder myHolder ;
        @Setter
        private String myRoomId ;
        public RoomItemAbstractMouseListener(RoomItemViewHolder myHolder, String myRoomId,int pos) {
            this.myHolder = myHolder;
            this.myRoomId = myRoomId;
            this.position = pos;
            new RoomItemJPopupMenu(position, RoomItemAbstractMouseListener.this.myRoomId);
        }


        @Override
        public void mouseReleased(MouseEvent e) {
            if (e.getButton() == MouseEvent.BUTTON1) {
                if (selectedViewHolder != myHolder) {
                    //之前选择的房间背景色去掉
                    if (selectedViewHolder != null) {
                        selectedViewHolder.setItemState(RoomItemViewHolder.ItemState.NORMAL);
                    }
                    // 进入房间
                    RoomsPanel.getContext().enterRoom(myRoomId);

                    selectedViewHolder = myHolder;
                    myHolder.setItemState(RoomItemViewHolder.ItemState.SELECTED);
                }
            }else if(e.getButton() == MouseEvent.BUTTON3){
                if (jPopupMenu == null) {
                    jPopupMenu = new WeakReference<>(new RoomItemJPopupMenu(position, myRoomId));
                }
                RoomItemJPopupMenu jPopupMenuLocal = jPopupMenu.get();
                if (jPopupMenuLocal == null) {
                    jPopupMenuLocal = new RoomItemJPopupMenu(position, myRoomId);
                    jPopupMenu = new WeakReference<>(jPopupMenuLocal);
                } else {
                    jPopupMenuLocal.setPosition(position);
                    jPopupMenuLocal.setMyRoomId(myRoomId);
                }
                jPopupMenuLocal.show(e.getComponent(), e.getX(), e.getY());
            }
        }


        @Override
        public void mouseEntered(MouseEvent e) {
            if (selectedViewHolder != myHolder) {
                myHolder.setItemState(RoomItemViewHolder.ItemState.HOVER);
            }
        }

        @Override
        public void mouseExited(MouseEvent e) {
            if (selectedViewHolder != myHolder) {
                myHolder.setItemState(RoomItemViewHolder.ItemState.NORMAL);
            }
        }
    };

    @Override
    public void removeAllListenersRecursively(Component comp) {

    }
}
