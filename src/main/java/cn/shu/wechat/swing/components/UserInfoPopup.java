package cn.shu.wechat.swing.components;

import cn.shu.wechat.api.ContactsTools;
import cn.shu.wechat.api.MessageTools;
import cn.shu.wechat.core.Core;
import cn.shu.wechat.dto.response.msg.send.WebWXSendMsgResponse;
import cn.shu.wechat.entity.Contacts;
import cn.shu.wechat.swing.frames.ImageViewerFrame;
import cn.shu.wechat.swing.frames.MainFrame;
import cn.shu.wechat.swing.media.HeadLoadingSwingWorker;
import cn.shu.wechat.utils.*;
import lombok.extern.log4j.Log4j2;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.io.IOException;

/**
 * Created by 舒新胜 on 07/06/2017.
 */
@Log4j2
public class UserInfoPopup extends RCPopupMenu {
    private JPanel contentPanel;
    private JLabel avatarLabel;
    private JLabel usernameLabel;
    private Contacts contacts;
    private JLabel areaLabel;
    private JLabel genderLabel;
    private JLabel remarkNameLabel;
    private JLabel signatureLabel;
    private JLabel chat;

    private UserInfoPopup() {
        initComponents();
        initView();
        setListener();

    }

    private static final class ContextHolder {
        static final UserInfoPopup Context = new UserInfoPopup();
    }

    public static UserInfoPopup getInstance(){
        return ContextHolder.Context;
    }

    /**
     * 显示指定联系人信息
     * @param contacts
     */
    public void setContacts(Contacts contacts){
        this.contacts =contacts;
        areaLabel.setText("地区："+contacts.getProvince()+" "+contacts.getCity());
        if (contacts.getSex() !=null){
            if (contacts.getSex() == 1){
                genderLabel.setIcon( IconUtil.getIcon(this,"/image/man.png"));
            }else if (contacts.getSex() == 2){
                genderLabel.setIcon( IconUtil.getIcon(this,"/image/woman.png"));
            }else{
                genderLabel.setIcon(null);
            }

        }else{
            genderLabel.setIcon(null);
        }
        if (contacts.getGroupName()!=null&&contacts.getGroupName().startsWith("@@")){
            String memberNickNameOfGroup = ContactsTools.getMemberNickNameOfGroup(contacts.getGroupName(), contacts.getUsername());
            usernameLabel.setText(memberNickNameOfGroup == null ?contacts.getNickname():memberNickNameOfGroup);
        }else{
            String memberNickNameOfGroup = ContactsTools.getContactNickNameByUserName(contacts.getUsername());
            usernameLabel.setText(memberNickNameOfGroup == null ?contacts.getNickname():memberNickNameOfGroup);
        }
        if (Core.getMemberMap().containsKey(contacts.getUsername()) && contacts.getTicket()==null) {
            chat.setIcon(IconUtil.getIcon(this, "/image/chat.png", 20, 20));
            chat.setToolTipText("开始聊天");
            chat.setVisible(true);
        }else{
            chat.setIcon(IconUtil.getIcon(this,"/image/add.png"));
            chat.setToolTipText("添加好友");
            chat.setVisible(true);
        }



        new HeadLoadingSwingWorker(avatarLabel,contacts).big(220,220).loadAvatar();

        remarkNameLabel.setText("备注："+contacts.getRemarkname());
        signatureLabel.setText("签名："+contacts.getSignature());
        signatureLabel.setToolTipText(contacts.getSignature());
    }
    private void initComponents() {
        setBackground(Colors.WINDOW_BACKGROUND_LIGHT);
        contentPanel = new JPanel();
        contentPanel.setPreferredSize(new Dimension(220, 350));
        contentPanel.setBackground(Colors.WINDOW_BACKGROUND_LIGHT);

        avatarLabel = new JLabel();
        usernameLabel = new JLabel();

        areaLabel =new JLabel();
        areaLabel.setForeground(Color.GRAY);
        areaLabel.setFont(FontUtil.getDefaultFont(14));

        genderLabel =new JLabel();

        remarkNameLabel =new JLabel();
        remarkNameLabel.setForeground(Color.GRAY);
        remarkNameLabel.setFont(FontUtil.getDefaultFont(14));

        signatureLabel = new JLabel();
        signatureLabel.setForeground(Color.GRAY);
        signatureLabel.setFont(FontUtil.getDefaultFont(14));

        chat = new JLabel();
        chat.setVisible(true);
    }

    private void initView() {
        add(contentPanel);
        setBorder(new EmptyBorder(0,0,0,0));
        contentPanel.setLayout(new GridBagLayout());
        contentPanel.setBorder(new EmptyBorder(0,0,0,0));
        contentPanel.setBackground(Colors.CARD_BACKGROUND);
        //头像
        avatarLabel.setPreferredSize(new Dimension(220, 200));
        avatarLabel.setHorizontalAlignment(JLabel.CENTER);
        //个人信息
        JPanel infoPanel = new JPanel(new GridLayout(4,1,0,0));
        infoPanel.setPreferredSize(new Dimension(220, 114));
        infoPanel.setBackground(Colors.CARD_BACKGROUND);
        JPanel nickNameArea = new JPanel(new BorderLayout(0,0));
        nickNameArea.setBackground(Colors.CARD_BACKGROUND);
        nickNameArea.add(usernameLabel,BorderLayout.WEST);
        nickNameArea.add(genderLabel,BorderLayout.CENTER);



        nickNameArea.add(chat,BorderLayout.EAST);
        usernameLabel.setFont(FontUtil.getDefaultIconFont());
        infoPanel.add(nickNameArea);

        infoPanel.add(signatureLabel);
        infoPanel.add(remarkNameLabel);
        infoPanel.add(areaLabel);
        infoPanel.setBorder(new EmptyBorder(0,10,0,10));
        contentPanel.add(avatarLabel, new GBC(0, 0)
                .setFill(GridBagConstraints.BOTH)
                .setWeight(1, 1));
        contentPanel.add(infoPanel, new GBC(0, 1)
                //.setInsets(10,10,10,10)
                .setFill(GridBagConstraints.HORIZONTAL)
                .setWeight(1, 1));

    }

    private void setListener() {
        chat.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                if (Core.getMemberMap().containsKey(contacts.getUsername())
                        && contacts.getTicket()==null) {
                    ChatUtil.openOrCreateDirectChat(contacts.getUsername());
                    setVisible(false);
                }else{
                    setVisible(false);
                    ExecutorServiceUtil.getGlobalExecutorService().execute(new Runnable() {
                        @Override
                        public void run() {
                            WebWXSendMsgResponse webWXSendMsgResponse = null;
                            try {
                                webWXSendMsgResponse = MessageTools.addFriend(contacts.getUsername(), contacts.getTicket());
                                if (webWXSendMsgResponse.getBaseResponse().getRet() == 0) {
                                    //Core.getMemberMap().put(contacts.getUsername(),contacts);
                                    ChatUtil.openOrCreateDirectChat(contacts.getUsername());
                                    contacts.setTicket(null);
                                }
                            } catch (IOException | InterruptedException ex) {
                                log.error(ex);
                            }


                        }
                    });

                }

                super.mouseClicked(e);
            }
        });

        avatarLabel.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                setVisible(false);
                // 大头像可能触发网络下载，放到后台线程加载，避免阻塞 EDT
                ExecutorServiceUtil.getGlobalExecutorService().execute(() -> {
                    Image bufferedImage = AvatarUtil.createOrLoadBigAvatar(contacts);
                    SwingUtilities.invokeLater(() -> {
                        if (bufferedImage == null) {
                            JOptionPane.showMessageDialog(MainFrame.getContext(), "图片下载中...", "文件不存在", JOptionPane.WARNING_MESSAGE);
                            return;
                        }
                        ImageViewerFrame.getInstance().topShow(bufferedImage);
                    });
                });
                super.mouseClicked(e);
            }
        });
    }

    @Override
    public void setVisible(boolean visible) {
        if (!visible) {
            Icon icon = avatarLabel.getIcon();
            if (icon instanceof ImageIcon) {
                Image image = ((ImageIcon) icon).getImage();
                if (image != null) {
                    image.flush();  // 主动释放图像缓存
                }
            }
            avatarLabel.setIcon(null);  // 解除引用，便于GC回收
        }
        super.setVisible(visible);
    }
}
