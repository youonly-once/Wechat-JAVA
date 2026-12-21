package cn.shu.wechat.swing.adapter.contacts;

import cn.shu.wechat.api.ContactsTools;
import cn.shu.wechat.core.Core;
import cn.shu.wechat.entity.Contacts;
import cn.shu.wechat.swing.adapter.BaseAdapter;
import cn.shu.wechat.swing.adapter.HeaderViewHolder;
import cn.shu.wechat.swing.adapter.ListItemViewHolder.ItemState;
import cn.shu.wechat.swing.components.Colors;
import cn.shu.wechat.swing.components.RCBorder;
import cn.shu.wechat.swing.listener.AbstractMouseListener;
import cn.shu.wechat.swing.media.HeadLoadingSwingWorker;
import cn.shu.wechat.swing.panels.RightPanel;
import cn.shu.wechat.swing.panels.UserInfoPanel;
import cn.shu.wechat.utils.FontUtil;
import cn.shu.wechat.utils.HtmlTextUtil;
import org.apache.commons.lang3.StringUtils;

import javax.swing.*;
import java.awt.*;
import java.awt.event.MouseEvent;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

/**
 * Created by 舒新胜 on 17-5-30.
 */
public class ContactsItemsAdapter extends BaseAdapter<ContactsItemViewHolder> {

    /**
     * 当前显示的联系人列表
     */
    private final List<String> contactsItems;

    /**
     * 所有联系人Holders
     */
    private final List<ContactsItemViewHolder> viewHolders = new ArrayList<>();

    @Override
    public Map<Integer, String> getPositionMap() {
        return positionMap;
    }

    Map<Integer, String> positionMap = new TreeMap<>();

    /**
     * 当前被选中的联系人
     */
    private ContactsItemViewHolder selectedViewHolder;

    public ContactsItemsAdapter(List<String> contactsItems) {
        this.contactsItems = contactsItems;

        if (contactsItems != null) {
            processData();
        }
    }

    @Override
    public int getCount() {
        return contactsItems.size();
    }

    @Override
    public ContactsItemViewHolder onCreateViewHolder(int viewType, int subViewType, int position) {

        //避免重复创建
        ContactsItemViewHolder contactsItemViewHolder;
        if (viewHolders.size() > position){
            //存在
            contactsItemViewHolder = viewHolders.get(position);
            if (contactsItemViewHolder == null){
                contactsItemViewHolder = new ContactsItemViewHolder();
                viewHolders.set(position,contactsItemViewHolder);
            }
        }else{
            contactsItemViewHolder = new ContactsItemViewHolder();
            viewHolders.add(position,contactsItemViewHolder);
        }
        return contactsItemViewHolder;
    }

    @Override
    public HeaderViewHolder onCreateHeaderViewHolder(int viewType, int position) {
        if (positionMap.containsKey(position)){
            return new ContactsHeaderViewHolder(positionMap.get(position));
        }
        return null;
    }

    @Override
    public void onBindHeaderViewHolder(HeaderViewHolder viewHolder, int position) {
        ContactsHeaderViewHolder holder = (ContactsHeaderViewHolder) viewHolder;
        holder.setPreferredSize(new Dimension(100, 25));
        holder.setBackground(Colors.SCROLL_BAR_TRACK_LIGHT);
        holder.setBorder(new RCBorder(RCBorder.BOTTOM, Colors.BG_GRAY));
        holder.setOpaque(true);

        holder.letterLabel = new JLabel();
        holder.letterLabel.setText(holder.getLetter());
        holder.letterLabel.setForeground(Colors.DARK);
        holder.letterLabel.setFont(FontUtil.getDefaultFont(14, Font.BOLD));
        holder.setLayout(new BorderLayout());
        holder.add(holder.letterLabel, BorderLayout.WEST);
    }

    @Override
    public void onBindViewHolder(ContactsItemViewHolder viewHolder, int position) {

        String username = contactsItems.get(position);

        new HeadLoadingSwingWorker(viewHolder.avatar, username).loadAvatar();

        // 联系人名称来自接口/数据库，可能残留 HTML 表情片段，绑定到界面时统一净化
        viewHolder.roomName.setText(HtmlTextUtil.toDisplayText(ContactsTools.getContactDisplayNameByUserName(username)));
        if (viewHolder.mouseListener!=null){
            viewHolder.removeMouseListener(viewHolder.mouseListener);
        }
        viewHolder.mouseListener =  new AbstractMouseListener() {
            @Override
            public void mouseClicked(MouseEvent e) {
                UserInfoPanel.getContext().setContacts(Core.getMemberMap().get(username));
                RightPanel.getContext().show(RightPanel.USER_INFO);

                // 之前选中的联系人恢复普通态，当前项高亮，与会话列表一致
                if (selectedViewHolder != null && selectedViewHolder != viewHolder) {
                    selectedViewHolder.setItemState(ItemState.NORMAL);
                }
                selectedViewHolder = viewHolder;
                viewHolder.setItemState(ItemState.SELECTED);
            }

            @Override
            public void mouseEntered(MouseEvent e) {
                if (selectedViewHolder != viewHolder) {
                    viewHolder.setItemState(ItemState.HOVER);
                }
            }

            @Override
            public void mouseExited(MouseEvent e) {
                if (selectedViewHolder != viewHolder) {
                    viewHolder.setItemState(ItemState.NORMAL);
                }
            }
        };
        viewHolder.addMouseListener(viewHolder.mouseListener);

        // 列表重建后按当前选中项恢复高亮
        viewHolder.setItemState(selectedViewHolder == viewHolder ? ItemState.SELECTED : ItemState.NORMAL);
    }

    public void processData() {

        positionMap.clear();
        contactsItems.sort((o1, o2) -> {
            Contacts contacts1 = Core.getMemberMap().get(o1);
            Contacts.ContactsType type = contacts1.getType();

            Contacts contacts2 = Core.getMemberMap().get(o2);
            Contacts.ContactsType type2 = contacts2.getType();

            String tc = ContactsTools.getContactDisplayNameInitialByUserName(contacts1);
            String oc = ContactsTools.getContactDisplayNameInitialByUserName(contacts2);
            return type.equals(type2) ? tc.compareTo(oc) : type.code - type2.code;

        });
        int index = 0;
        String lastChara = "";
        for (String username : contactsItems) {
            Contacts item = Core.getMemberMap().get(username);
            if (item.getType()!= Contacts.ContactsType.ORDINARY_USER){
                if (!item.getType().desc.equals(lastChara)){
                    lastChara = item.getType().desc;
                    positionMap.put(index, item.getType().desc);
                }
            }else{
                String selling = ContactsTools.getContactDisplayNameInitialByUserName(username);
                if (StringUtils.isEmpty(selling)) {
                    selling = "#";
                }
                String ch = selling.substring(0, 1).toUpperCase();
                if (!ch.equals(lastChara)) {
                    lastChara = ch;
                    positionMap.put(index, ch);
                }
            }

            index++;
        }
    }
}
