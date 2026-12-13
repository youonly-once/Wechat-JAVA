package cn.shu.wechat.core;

import cn.shu.wechat.api.ContactsTools;
import cn.shu.wechat.api.MessageTools;
import cn.shu.wechat.constant.DownloadType;
import cn.shu.wechat.constant.WxRespConstant;
import cn.shu.wechat.dto.response.sync.AddMsgList;
import cn.shu.wechat.entity.Contacts;
import cn.shu.wechat.entity.Message;
import cn.shu.wechat.entity.RoomItem;
import cn.shu.wechat.entity.subtype.MessageFactory;
import cn.shu.wechat.mapper.MessageMapper;
import cn.shu.wechat.service.IMsgHandlerFace;
import cn.shu.wechat.service.LoginService;
import cn.shu.wechat.swing.frames.MainFrame;
import cn.shu.wechat.swing.panels.chat.ChatPanelContainer;
import cn.shu.wechat.swing.panels.left.tabcontent.RoomsPanel;
import cn.shu.wechat.task.DownloadManager;
import cn.shu.wechat.task.DownloadTask;
import cn.shu.wechat.utils.ChatUtil;
import cn.shu.wechat.utils.ExecutorServiceUtil;
import cn.shu.wechat.utils.LogUtil;
import jakarta.annotation.Resource;
import lombok.extern.log4j.Log4j2;
import org.apache.commons.lang3.StringUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import javax.swing.*;
import java.util.ArrayList;
import java.util.List;

import static cn.shu.wechat.constant.WxRespConstant.WXReceiveMsgCodeEnum.MSGTYPE_TEXT;

/**
 * 消息处理中心
 *
 * @author ShuXinSheng
 * @version 1.1
 * @date 创建时间：2017年5月14日 下午12:47:50
 */
@Log4j2
@Component
public class MsgCenter {
    /**
     * 消息处理类
     */
    @Resource
    private IMsgHandlerFace msgHandler;

    @Resource
    private MessageMapper messageMapper;
    @Autowired
    private LoginService loginService;

    // @Resource
  //  private LoginService loginService;

    /**
     * 群消息处理
     *
     * @param msg 消息
     */
    public static void groupMsgFormat(AddMsgList msg) {
        // 群消息与普通消息不同的是在其消息体（Content）中会包含发送者id及":<br/>"消息，
        // 这里需要处理一下，去掉多余信息，只保留消息内容
        //"群成员UserName:<br/>消息内容"
        if (!msg.getFromUserName().startsWith("@@") && !msg.getToUserName().startsWith("@@")) {
            return;
        }
        msg.setGroupMsg(Boolean.TRUE);
        if (msg.getFromUserName().equals(Core.getUserName())) {
            msg.setMemberName(Core.getUserName());
        } else {
            String content = msg.getContent();
            int index = content.indexOf(":<br/>");
            if (index != -1) {
                msg.setContent(content.substring(index + ":<br/>".length()));
                //发送消息的人
                msg.setMemberName(content.substring(0, index));
            }
        }


    }

    /**
     * 处理额外消息
     *
     * @param msg
     */
    private void processExtra(AddMsgList msg) {
        //需要发送的消息
        List<Message> messages = null;
        switch (msg.getType()) {
            case MSGTYPE_MAP:
                messages = msgHandler.mapMsgHandle(msg);
                break;
            case MSGTYPE_TEXT:
                messages = msgHandler.textMsgHandle(msg);
                break;
            case MSGTYPE_IMAGE:
                messages = msgHandler.picMsgHandle(msg);
                break;
            case MSGTYPE_VOICE:
                messages = msgHandler.voiceMsgHandle(msg);
                break;
            case MSGTYPE_VIDEO:
            case MSGTYPE_MICROVIDEO:
                messages = msgHandler.videoMsgHandle(msg);
                break;
            case MSGTYPE_EMOTICON:
                messages = msgHandler.emotionMsgHandle(msg);
                break;
            case MSGTYPE_APP:
                messages = msgHandler.appMsgHandle(msg);
                break;
            case MSGTYPE_VOIPMSG:
                break;
            case MSGTYPE_VOIPNOTIFY:
                break;
            case MSGTYPE_VOIPINVITE:
                break;
            case MSGTYPE_LOCATION:
                break;
            case MSGTYPE_SYS:
            case MSGTYPE_STATUSNOTIFY:
                messages = msgHandler.systemMsgHandle(msg);
                break;
            case MSGTYPE_SYSNOTICE:
                break;
            case MSGTYPE_POSSIBLEFRIEND_MSG:
                break;
            case MSGTYPE_VERIFYMSG:
                messages = msgHandler.addFriendMsgHandle(msg);
                break;
            case MSGTYPE_SHARECARD:
                messages = msgHandler.nameCardMsgHandle(msg);
                break;
            case MSGTYPE_RECALLED:
                messages = msgHandler.undoMsgHandle(msg);
                break;
            case UNKNOWN:
            default:
                log.warn(LogUtil.printFromMeg(msg, msg.getType().getCode()));
                break;
        }
        if (messages == null){
            messages = new ArrayList<>();
        }
        MessageTools.sendMsgByUserId(messages);
        ChatUtil.addMineNewMsg(messages);

    }


    /**
     * 更新UI
     *  @param message
     * @param msg
     * @param contacts
     */
    private void updateUI(Message message, AddMsgList msg, Contacts contacts) {
        if (message == null){
            return;
        }
        //################聊天面板消息处理###########3333
        //未读消息数量
        int msgUnReadCount = 1;
        //消息预览文本
        String previewLastMsg = "";

        //是否闪烁任务栏图标
        boolean isFlashingTray =true;
        //是否消息有新消息
        boolean newMsgLabel = true;
        //新增消息列表
        String userName = msg.getFromUserName();

        if (userName.startsWith("@@")) {
            //群消息
            if (Core.getUserName().equals(msg.getMemberName())) {
                //自己在群里发的消息
                msgUnReadCount = 0;
                isFlashingTray = false;
                newMsgLabel  = false;
                previewLastMsg = "我: "+message.getPlaintext();
            } else {
                //其他人在群里发的消息
                if (isCurrRoom(message)) {
                    msgUnReadCount = 0;
                    isFlashingTray = !MainFrame.getContext().isActive();
                    newMsgLabel  = false;
                }
                previewLastMsg = ContactsTools.getMemberDisplayNameOfGroup(userName, msg.getMemberName()) + ": "+message.getPlaintext();
            }
        } else{
            //自己的消息，默认已读
            if (userName.equals(Core.getUserName())) {
                msgUnReadCount = 0;
                isFlashingTray = false;
                newMsgLabel =false;
                previewLastMsg =  message.getPlaintext();
                userName = msg.getToUserName();

            } else {
                //其他人的消息
                if (isCurrRoom(message)) {
                    msgUnReadCount = 0;
                    isFlashingTray = !MainFrame.getContext().isActive();
                    newMsgLabel  = false;
                }
                previewLastMsg =  message.getPlaintext();
            }

        }
        if (Boolean.TRUE.equals(ChatUtil.isAtMe(userName, previewLastMsg))){
            isFlashingTray = true;
        }
        if(ContactsTools.isMute(contacts)){
            msgUnReadCount = 0;
            isFlashingTray = false;
        }

        if (isFlashingTray){
            MainFrame.getContext().setTrayFlashing(true,ContactsTools.getContactDisplayNameByUserName(contacts),msg.getPlainText());
            msgUnReadCount = 1;
        }

        //添加一条新消息
        ChatUtil.addNewMsg(message, userName, previewLastMsg, msgUnReadCount,ContactsTools.isMute(contacts),newMsgLabel);

    }

    /**
     * 判断是否为当前房间
     *
     * @param message 消息
     * @return {@code false 当前房间 }
     */
    private boolean isCurrRoom(Message message) {
        return message.getFromUsername().equals(ChatPanelContainer.getCurrRoomId())
                || message.getToUsername().equals(ChatPanelContainer.getCurrRoomId());
    }


    /**
     * 判断是否为本人发得消息
     *
     * @param message
     * @return
     */
    private boolean isSelfMessage(Message message) {
        return Core.getUserName().equals(message.getFromUsername())
                || Core.getUserName().equals(message.getFromMemberOfGroupUsername());
    }



    /**
     * 处理联系人修改消息
     *
     * @param contacts 联系人
     */
    public void handleModContact(Contacts contacts) {
        log.info("联系人修改:{}",ContactsTools.getContactDisplayNameByUserName(contacts));
        if (contacts != null) {
            if (ContactsTools.isRoomContact(contacts)) {
                DownloadTask<Void> objectDownloadTask = new DownloadTask<>();
                objectDownloadTask.setGroupName(contacts.getUsername());
                objectDownloadTask.setType(DownloadType.GetBatchContacts);
                DownloadManager.submit(objectDownloadTask);
            }else{
                ContactsTools.addContacts(contacts);
            }

        }

    }

    /**
     * 处理联系人修改消息
     *
     * @param modContactList
     */
    public void handleModContact(List<Contacts> modContactList) {

        if (modContactList != null && !modContactList.isEmpty()) {
            for (Contacts contacts : modContactList) {
                handleModContact(contacts);
            }

        }

    }

    /**
     * 处理系统通知消息（msgType=51）
     * <p>
     * 该类型不产生聊天消息，只负责会话列表同步：
     * <ul>
     *   <li>INITED / SYNC_CONV：按 StatusNotifyUserName 批量补齐会话列表</li>
     *   <li>ENTER_SESSION / READED：其他平台已读的通知，清除未读数并将会话置顶</li>
     * </ul>
     *
     * @param msg 系统通知消息
     */
    private void handleStatusNotify(AddMsgList msg) {
        switch (WxRespConstant.WXReceiveMsgStatusNotifyCodeEnum.getByCode(msg.getStatusNotifyCode())) {
            case INITED, SYNC_CONV -> {
                if (StringUtils.isBlank(msg.getStatusNotifyUserName())) {
                    return;
                }
                List<RoomItem> rooms = new ArrayList<>();
                for (String userId : msg.getStatusNotifyUserName().split(",")) {
                    Contacts roomContact = Core.getMemberMap().get(userId);
                    if (roomContact != null) {
                        rooms.add(new RoomItem(roomContact, "", 0, false));
                    }
                }
                SwingUtilities.invokeLater(() -> RoomsPanel.getContext().addRoom(rooms));
            }
            case ENTER_SESSION, READED, QUIT_SESSION -> {
                //=============用户在其他平台消息已读的通知=============
                String toUserName = msg.getToUserName();
                //更新聊天列表未读数量
                RoomsPanel.getContext().hasRead(toUserName);
                if (!Core.getRecentContacts().contains(toUserName)
                        && !(ContactsTools.getContactNickNameByUserName(toUserName)).startsWith("未知-")) {
                    SwingUtilities.invokeLater(() -> {
                        RoomsPanel.getContext().addRoomFirst(toUserName);
                        Core.getRecentContacts().add(toUserName);
                    });
                }
            }
            default -> log.debug("忽略系统通知：statusNotifyCode={}", msg.getStatusNotifyCode());
        }
    }

    /**
     * 接收消息，放入队列
     *
     * @param msg 新消息
     * @author ShuXinSheng
     * @date 2017年4月23日 下午2:30:48
     */
    public void handleNewMsg(AddMsgList msg) {
        groupMsgFormat(msg);
        Contacts contacts = ContactsTools.loadUserInfo(msg.getFromUserName(), msg.getToUserName(), msg.getMemberName(), msg);

        if (msg.getNewMsgId() != Long.parseLong(msg.getMsgId())) {
            log.error("newMsgId！=msgId");
        }


        //消息类型封装
        WxRespConstant.WXReceiveMsgCodeEnum msgType = WxRespConstant.WXReceiveMsgCodeEnum.getByCode(msg.getMsgType());
        //=============地图消息，特殊处理=============
        if (msgType == MSGTYPE_TEXT && !StringUtils.isEmpty(msg.getUrl())) {
            //地图消息 地图消息的发送
            msg.setMsgType(WxRespConstant.WXReceiveMsgCodeEnum.MSGTYPE_MAP.getCode());
            msgType = WxRespConstant.WXReceiveMsgCodeEnum.MSGTYPE_MAP;
        }



        msg.setType(msgType);

        //=============系统通知：会话列表同步、已读状态更新（不产生聊天消息）=============
        if (msgType == WxRespConstant.WXReceiveMsgCodeEnum.MSGTYPE_STATUSNOTIFY) {
            handleStatusNotify(msg);
            return;
        }


        //=============打印日志==============
        String logStr = LogUtil.printFromMeg(msg, msgType.getDesc());
        //=============如果是当前正在聊天的房间，收到对方发来的消息，则给手机发送消息已读通知==============
        if (msg.getFromUserName().equals(ChatPanelContainer.getCurrRoomId()) && MainFrame.getContext().isActive()) {
            ExecutorServiceUtil.getGlobalExecutorService().execute(() -> {
                try {
                    MessageTools.sendStatusNotify(msg.getFromUserName());
                } catch (Exception e) {
                    log.warn(e.getMessage());
                }
            });
        }
        log.info(logStr);

        // ====== 消息预处理（类型专属逻辑由子类 prepareIncoming 多态实现）======

        try {
            Message  message = MessageFactory.prepareIncoming(msg);
            if (message != null) {
                //聊天界面
                if (contacts != null) {
                    //联系人修改
                    updateUI(message, msg, contacts);
                }

                messageMapper.insertSelective(message);
            }
        } catch (Exception e) {
            log.warn("消息预处理失败: msgType={}, 回退默认处理", msg.getMsgType(), e);
        }

        processExtra(msg);

    }

    /**
     * 文本消息格式化
     * @param msg 消息
     */
    private void textMsgFormat(AddMsgList msg){
        String content = msg.getContent();
        //获取自己在群里的备注
        String groupMyUserNickNameOfGroup = ContactsTools.getMemberDisplayNameOfGroup(msg.getFromUserName(), Core.getUserName());
        //判断是否@自己
        if ( groupMyUserNickNameOfGroup!= null
                && content.contains("@" + groupMyUserNickNameOfGroup + " ")) {
            msg.setMentionMe(true);
            //消息发送成员昵称
            String groupOtherUserNickNameOfGroup =
                    ContactsTools.getMemberDisplayNameOfGroup(msg.getFromUserName(), msg.getMemberName());
            msg.setMentionMeUserNickName(groupOtherUserNickNameOfGroup);
        }
        //@用户后面的空白符 JLabel不支持显示  需要替换
        msg.setContent(content.replace(" "," "));
    }
}
