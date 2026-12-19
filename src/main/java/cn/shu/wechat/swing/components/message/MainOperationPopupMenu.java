package cn.shu.wechat.swing.components.message;

import cn.shu.wechat.core.Core;
import cn.shu.wechat.swing.components.Colors;
import cn.shu.wechat.swing.components.RCMainOperationMenuItemUI;
import cn.shu.wechat.swing.components.RCPopupMenu;
import cn.shu.wechat.swing.frames.CreateGroupDialog;
import cn.shu.wechat.swing.frames.MainFrame;
import cn.shu.wechat.swing.frames.SystemConfigDialog;
import cn.shu.wechat.swing.panels.ChartPopupMenu;
import cn.shu.wechat.utils.AvatarUtil;
import cn.shu.wechat.utils.IconUtil;

import javax.swing.*;
import javax.swing.border.LineBorder;
import java.awt.*;
import java.awt.event.ActionEvent;

/**
 *
 * @author 舒新胜
 * @date 2017/6/5
 */
public class MainOperationPopupMenu extends RCPopupMenu {
    public MainOperationPopupMenu() {
        initMenuItem();
    }

    private void initMenuItem() {
        JMenuItem createRoomMenuItem = new JMenuItem("创建群聊");
        JMenuItem statistics = new JMenuItem("好友统计");
        JMenuItem setting = new JMenuItem("系统设置");
        JMenuItem lock = new JMenuItem("密码锁屏");
        JMenuItem refreshIcon = new JMenuItem("刷新图标");
        JMenuItem refreshAvatar = new JMenuItem("刷新头像");
        Cursor handCursor = new Cursor(Cursor.HAND_CURSOR);

        createRoomMenuItem.setUI(new RCMainOperationMenuItemUI());
        createRoomMenuItem.addActionListener(new AbstractAction() {
            @Override
            public void actionPerformed(ActionEvent e) {
                showCreateGroupDialog();
            }
        });
        createRoomMenuItem.setIcon(IconUtil.getIcon(this, "/image/chat.png", 20, 20));
        createRoomMenuItem.setCursor(handCursor);
        createRoomMenuItem.setHorizontalAlignment(SwingConstants.LEFT);
        statistics.setUI(new RCMainOperationMenuItemUI());
        statistics.setIcon(IconUtil.getIcon(this, "/image/chart.png", 20, 20));
        statistics.addActionListener(e -> {
            ChartPopupMenu instance = ChartPopupMenu.getInstance(Core.getUserName());
            int posX =  (MainFrame.getContext().currentWindowWidth - instance.getWidth()) / 2;
            int  posY =  (MainFrame.getContext().currentWindowHeight - instance.getHeight()) / 2;

            instance.show(MainFrame.getContext(), posX, posY);
        });
        statistics.setIconTextGap(5);
        statistics.setCursor(handCursor);

        setting.setUI(new RCMainOperationMenuItemUI());
        setting.addActionListener(new AbstractAction() {
            @Override
            public void actionPerformed(ActionEvent e) {

                SystemConfigDialog dialog = new SystemConfigDialog(MainFrame.getContext(), true);
                dialog.setVisible(true);
            }
        });
        setting.setIcon(IconUtil.getIcon(this,"/image/setting.png",20,20));
        setting.setCursor(handCursor);

        refreshAvatar.setUI(new RCMainOperationMenuItemUI());
        refreshAvatar.addActionListener(new AbstractAction() {
            @Override
            public void actionPerformed(ActionEvent e) {
                AvatarUtil.invalidateAvatarCache();
            }
        });
        refreshAvatar.setIcon(IconUtil.getIcon(this, "/image/refresh_#707070.png", 20, 20));
        refreshAvatar.setHorizontalAlignment(SwingConstants.LEFT);
        refreshAvatar.setCursor(handCursor);

        refreshIcon.setUI(new RCMainOperationMenuItemUI());
        refreshIcon.addActionListener(new AbstractAction() {
            @Override
            public void actionPerformed(ActionEvent e) {
                IconUtil.destroyMapCache();
            }
        });
        refreshIcon.setIcon(IconUtil.getIcon(this, "/image/refresh.png", 20, 20));
        refreshIcon.setHorizontalAlignment(SwingConstants.LEFT);
        refreshIcon.setCursor(handCursor);


        lock.setUI(new RCMainOperationMenuItemUI());
        lock.addActionListener(new AbstractAction() {
            @Override
            public void actionPerformed(ActionEvent e) {
                MainFrame.getContext().lock();
            }
        });
        lock.setIcon(IconUtil.getIcon(this, "/image/lock.png",20,20));
        lock.setCursor(handCursor);

        this.add(createRoomMenuItem);
        this.add(statistics);
        this.add(refreshIcon);
        this.add(refreshAvatar);
        this.add(lock);
        this.add(setting);

        setBorder(new LineBorder(Colors.SCROLL_BAR_TRACK_LIGHT));
        setBackground(Colors.CARD_BACKGROUND);
    }

    /**
     * 弹出创建群聊窗口
     */
    private void showCreateGroupDialog() {
        CreateGroupDialog dialog = new CreateGroupDialog(MainFrame.getContext(), true);
        dialog.setVisible(true);

    }
}
