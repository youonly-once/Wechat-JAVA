package cn.shu.wechat.core;

import cn.shu.wechat.api.ContactsTools;
import cn.shu.wechat.api.DownloadTools;
import cn.shu.wechat.api.MessageTools;
import cn.shu.wechat.constant.DownloadType;
import cn.shu.wechat.constant.WxRespConstant;
import cn.shu.wechat.constant.WxURLEnum;
import cn.shu.wechat.dto.request.msg.url.WXMsgUrl;
import cn.shu.wechat.dto.response.msg.send.WebWXSendMsgResponse;
import cn.shu.wechat.dto.response.sync.AddMsgList;
import cn.shu.wechat.dto.response.sync.RecommendInfo;
import cn.shu.wechat.entity.Contacts;
import cn.shu.wechat.entity.Message;
import cn.shu.wechat.entity.RoomItem;
import cn.shu.wechat.entity.subtype.IncomingContext;
import cn.shu.wechat.entity.subtype.MessageFactory;
import cn.shu.wechat.entity.subtype.TextMessage;
import cn.shu.wechat.mapper.MessageMapper;
import cn.shu.wechat.service.IMsgHandlerFace;
import cn.shu.wechat.service.LoginService;
import cn.shu.wechat.swing.frames.MainFrame;
import cn.shu.wechat.swing.panels.chat.ChatPanelContainer;
import cn.shu.wechat.swing.panels.left.tabcontent.RoomsPanel;
import cn.shu.wechat.task.DownloadManager;
import cn.shu.wechat.task.DownloadTask;
import cn.shu.wechat.utils.*;
import com.alibaba.fastjson.JSON;
import jakarta.annotation.Resource;
import lombok.extern.log4j.Log4j2;
import org.apache.commons.lang3.StringUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import javax.swing.*;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDateTime;
import java.util.*;
import java.util.concurrent.CompletableFuture;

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
     * 下载文件
     */
    private void downloadFile(AddMsgList msg, String filename, String ext) {

        //下载资源文件
        String path = DownloadTools.getDownloadFilePath(msg, filename, ext);
        msg.setFilePath(path);

        DownloadTask<AddMsgList> downloadTask = new DownloadTask<>(msg, null);
        downloadTask.setType(DownloadType.FN);
        downloadTask.setDestPath(path);
        DownloadManager.submit(downloadTask);


    }

    /**
     * 下载文件
     */
    private void downloadFileByMsg(AddMsgList msg, String filename, String ext) {

        //下载资源文件
        String path = DownloadTools.getDownloadFilePath(msg, filename, ext);
        msg.setFilePath(path);
        Path pathP = Paths.get(path);
        DownloadTask<byte[]> downloadTask = new DownloadTask<>();
        downloadTask.setMsgId(msg.getMsgId());
        downloadTask.setTaskId(msg.getMsgId() + WXMsgUrl.SLAVE_TYPE);
        downloadTask.setType(DownloadType.ImgByteByMsgID);
        downloadTask.setResourceType(WXMsgUrl.SLAVE_TYPE);

        DownloadManager.submit(downloadTask).thenCompose(bytes->{
            if (bytes == null || bytes.length == 0) {
                downloadTask.setResourceType(WXMsgUrl.SLAVE_TYPE);
                downloadTask.setTaskId(msg.getMsgId() + WXMsgUrl.SLAVE_TYPE);
                return DownloadManager.submit(downloadTask);
            }else{
                return CompletableFuture.completedFuture(bytes);
            }
        }).thenAccept(bytes->{
            if (bytes != null && bytes.length > 0) {
                try {
                    Files.createDirectories(pathP.getParent());
                    Files.write(Paths.get(path), bytes);
                } catch (IOException e) {
                    throw new RuntimeException(e);
                }
            }
        });




    }

    /**
     * 下载消息缩略图
     */
    private void downloadThumImg(AddMsgList msg, String filename, String ext) {
        String pathSlave = DownloadTools.getDownloadThumImgPath(msg, filename, ext);
        msg.setSlavePath(pathSlave);
        AddMsgList addMsgList = new AddMsgList();
        addMsgList.setMsgId(msg.getMsgId());
        addMsgList.setNewMsgId(msg.getNewMsgId());
        addMsgList.setSlavePath(pathSlave);
        addMsgList.setMsgType(WxRespConstant.WXReceiveMsgCodeEnum.MSGTYPE_IMAGE.getCode());
        DownloadTask<String> downloadTask = new DownloadTask<>(addMsgList, null);
        downloadTask.setType(DownloadType.FN);
        downloadTask.setDestPath(pathSlave);
        downloadTask.setResourceType(WXMsgUrl.SLAVE_TYPE);
        DownloadManager.submit(downloadTask);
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
                log.info("联系人修改后重新群成员详细信息:{}",ContactsTools.getContactDisplayNameByUserName(contacts));
                DownloadTask<Void> objectDownloadTask = new DownloadTask<>();
                objectDownloadTask.setGroupName(contacts.getUsername());
                objectDownloadTask.setType(DownloadType.GetBatchContacts);
                DownloadManager.submitAwait(objectDownloadTask);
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
     * 接收消息，放入队列
     *
     * @param msg 新消息
     * @author ShuXinSheng
     * @date 2017年4月23日 下午2:30:48
     */
    public void handleNewMsg(AddMsgList msg, Contacts contacts) {
        //消息类型封装
        WxRespConstant.WXReceiveMsgCodeEnum msgType = WxRespConstant.WXReceiveMsgCodeEnum.getByCode(msg.getMsgType());
        //=============地图消息，特殊处理=============
        if (msgType == MSGTYPE_TEXT && !StringUtils.isEmpty(msg.getUrl())) {
            //地图消息 地图消息的发送
            msg.setMsgType(WxRespConstant.WXReceiveMsgCodeEnum.MSGTYPE_MAP.getCode());
            msgType = WxRespConstant.WXReceiveMsgCodeEnum.MSGTYPE_MAP;
        }
        //=============群消息处理=============
        //groupMsgFormat(msg);


        msg.setType(msgType);

        //=============打印日志==============
        String logStr = LogUtil.printFromMeg(msg, msgType.getDesc());
        //=============如果是当前房间 发送已读通知==============
        if (msg.getFromUserName().equals(ChatPanelContainer.getCurrRoomId()) && MainFrame.getContext().isActive()) {
            ExecutorServiceUtil.getGlobalExecutorService().execute(() -> {
                try {
                    MessageTools.sendStatusNotify(msg.getFromUserName());
                } catch (IOException | InterruptedException e) {
                    log.warn(e.getMessage());
                    throw new RuntimeException(e);
                }
            });
        }
        log.info(logStr);

        // ====== 消息预处理（类型专属逻辑由子类 prepareIncoming 多态实现）======
        IncomingContext incomingCtx = new IncomingContext();
        Message message = null;
        try {
            message = MessageFactory.prepareIncoming(msg, incomingCtx);
            if (message != null) {
                //聊天界面
                updateUI(message, msg,contacts);
                messageMapper.insertSelective(message);
            }
        } catch (Exception e) {
            log.warn("消息预处理失败: msgType={}, 回退默认处理", msg.getMsgType(), e);
          //  message = MessageFactory.fromAddMsgList(msg);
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
