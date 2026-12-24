package cn.shu.wechat.swing.adapter.room;

import cn.shu.wechat.api.ContactsTools;
import cn.shu.wechat.core.Core;
import cn.shu.wechat.entity.Contacts;
import cn.shu.wechat.swing.adapter.BaseAdapter;
import cn.shu.wechat.swing.components.Colors;
import cn.shu.wechat.swing.components.LineIcons;
import cn.shu.wechat.swing.components.UserInfoPopup;
import cn.shu.wechat.swing.listener.AbstractMouseListener;
import cn.shu.wechat.swing.media.HeadLoadingSwingWorker;
import cn.shu.wechat.utils.HtmlTextUtil;
import lombok.Setter;
import org.apache.commons.lang3.StringUtils;

import javax.swing.*;
import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.ArrayList;
import java.util.List;

/**
 * Created by 舒新胜 on 07/06/2017.
 */
public class RoomMembersAdapter extends BaseAdapter<RoomMembersItemViewHolder> {
    /**
     * 成员条末尾的"添加成员"操作项文案
     */
    public static final String ACTION_ADD_MEMBER = "添加成员";
    /**
     * 成员条末尾的"删除成员"操作项文案
     */
    public static final String ACTION_REMOVE_MEMBER = "删除成员";

    private final List<Contacts> members;
    private final List<RoomMembersItemViewHolder> viewHolders = new ArrayList<>();

    @Setter
    private MouseAdapter addMemberButtonMouseListener;
    @Setter
    private MouseAdapter removeMemberButtonMouseListener;
    /**
     * 当前选中的viewHolder
     */
    private RoomMembersItemViewHolder selectedViewHolder;
    public RoomMembersAdapter(List<Contacts> members) {
        this.members = members;
    }

    @Override
    public RoomMembersItemViewHolder onCreateViewHolder(int viewType,int subViewType, int position) {
        return new RoomMembersItemViewHolder();
    }

    public void setRoomName(JLabel roomName, String name) {
        roomName.setText(HtmlTextUtil.toDisplayText(name));
    }
    @Override
    public void onBindViewHolder(RoomMembersItemViewHolder viewHolder, int position) {
        Contacts contacts = members.get(position);
        // 复用格子时先复位底色，避免残留上一次的悬浮/选中色
        viewHolder.setBackground(Colors.LEFT_WINDOW_BACKGROUND);

        if (ACTION_ADD_MEMBER.equals(contacts.getDisplayname())) {
            viewHolder.setCursor(new Cursor(Cursor.HAND_CURSOR));
            viewHolder.avatar.setIcon(LineIcons.addMember(34));
            viewHolder.roomName.setText("添加");
            viewHolder.setToolTipText("添加成员");

            viewHolder.addMouseListener(new AbstractMouseListener() {
                @Override
                public void mouseClicked(MouseEvent e) {
                    if (addMemberButtonMouseListener != null) {
                        addMemberButtonMouseListener.mouseClicked(e);
                    }
                }

                @Override
                public void mouseEntered(MouseEvent e) {
                    viewHolder.setBackground(Colors.ITEM_SELECTED_LIGHT);
                    super.mouseEntered(e);
                }

                @Override
                public void mouseExited(MouseEvent e) {
                    viewHolder.setBackground(Colors.LEFT_WINDOW_BACKGROUND);

                }
            });
        } else if (ACTION_REMOVE_MEMBER.equals(contacts.getDisplayname())) {
            viewHolder.setCursor(new Cursor(Cursor.HAND_CURSOR));
            viewHolder.avatar.setIcon(LineIcons.removeMember(34));
            viewHolder.roomName.setText("移除");
            viewHolder.setToolTipText("删除成员");

            viewHolder.addMouseListener(new AbstractMouseListener() {
                @Override
                public void mouseEntered(MouseEvent e) {
                    viewHolder.setBackground(Colors.ITEM_SELECTED_LIGHT);
                    super.mouseEntered(e);
                }

                @Override
                public void mouseExited(MouseEvent e) {
                    viewHolder.setBackground(Colors.LEFT_WINDOW_BACKGROUND);

                }

                @Override
                public void mouseClicked(MouseEvent e) {
                    if (removeMemberButtonMouseListener != null) {
                        removeMemberButtonMouseListener.mouseClicked(e);
                    }
                }
            });
        } else {
            String userName = contacts.getUsername();
            String name = ContactsTools.getMemberDisplayNameOfGroup(contacts,userName);
            if (StringUtils.isEmpty(contacts.getGroupName())) {
                //非群成员头像
                new HeadLoadingSwingWorker(viewHolder.avatar, userName).loadAvatar();
            } else {
                new HeadLoadingSwingWorker(viewHolder.avatar, contacts.getGroupName(), userName).loadAvatar();
            }
            setRoomName(viewHolder.roomName, name);
            // 昵称超宽会被截断，悬浮时用提示气泡显示完整昵称
            viewHolder.setToolTipText(name);
            if (!name.equals(Core.getNickName())) {
                //TODO 重复添加事件了
                viewHolder.addMouseListener(new AbstractMouseListener() {
                    @Override
                    public void mouseClicked(MouseEvent e) {
                        if (selectedViewHolder != null){
                            selectedViewHolder.setBackground(Colors.LEFT_WINDOW_BACKGROUND);
                        }
                        selectedViewHolder = viewHolder;
                        viewHolder.setBackground(Colors.ITEM_SELECTED_LIGHT);

                        // 弹出用户信息面板
                        if (e.getButton() == MouseEvent.BUTTON1) {
                            UserInfoPopup userInfoPopup = UserInfoPopup.getInstance();
                            userInfoPopup.setContacts(contacts);
                            userInfoPopup.show(e.getComponent(), e.getX(), e.getY());
                        }


                        for (RoomMembersItemViewHolder holder : viewHolders) {
                            if (holder != viewHolder) {
                                holder.setBackground(Colors.LEFT_WINDOW_BACKGROUND);
                            }
                        }

                    }
                    @Override
                    public void mouseEntered(MouseEvent e) {
                        viewHolder.setBackground(Colors.ITEM_SELECTED_LIGHT);
                        super.mouseEntered(e);
                    }

                    @Override
                    public void mouseExited(MouseEvent e) {
                        viewHolder.setBackground(Colors.LEFT_WINDOW_BACKGROUND);

                    }
                });
            }
        }

    }


    @Override
    public int getCount() {
        return members.size();
    }

}