package cn.shu.wechat.entity.subtype;

import cn.shu.wechat.api.ContactsTools;
import cn.shu.wechat.constant.WxRespConstant;
import cn.shu.wechat.core.Core;
import cn.shu.wechat.dto.response.msg.send.WebWXSendMsgResponse;
import cn.shu.wechat.dto.response.sync.AddMsgList;
import cn.shu.wechat.entity.Message;
import cn.shu.wechat.entity.subtype.app.*;
import com.alibaba.fastjson.JSON;


import java.time.LocalDateTime;
import java.util.UUID;

/**
 * 消息实例工厂
 * <p>
 * 三个核心入口：
 * <ul>
 *   <li>{@link #prepareIncoming(AddMsgList)} — 入站消息预处理（多态分发到子类的 prepareIncoming 方法）</li>
 *   <li>{@link #fromAddMsgList(AddMsgList)} — 从 AddMsgList 构造对应的子类 Message 实例</li>
 *   <li>{@link #narrow(Message)} / {@link #narrowApp(Message)} — Message → 子类窄转型</li>
 * </ul>
 */
public class MessageFactory {

    private MessageFactory() {}

    /**
     * 入站消息预处理入口
     * <p>
     * 先构造对应子类实例 → 调用子类 prepareIncoming(msg, ctx) 完成类型专属处理（设 plaintext、下载资源、XML 解析等）。
     * 返回这个实例，后续可直接用来保存到数据库。
     *
     * @param msg 微信原始消息体（会被就地修改，如 setPlainText、setFilePath）
     * @return 已完成预处理的子类 Message 实例
     */
    public static Message prepareIncoming(AddMsgList msg) {


        Message m = instantiateByType(WxRespConstant.WXReceiveMsgCodeEnum.getByCode(msg.getMsgType())
                , WxRespConstant.WXReceiveMsgCodeOfAppEnum.getByCode(msg.getAppMsgType()));
        if (m == null){
            return null;
        }

        fillCommon(m, msg);

        // 做多态处理（改 msg 的 plaintext、调下载等）
        m.prepareIncoming(msg);

        m.downloadResource();

        return m;
    }


    // ==================== 类型分发：按 msgType 构造子类实例 ====================

    private static Message instantiateByType(WxRespConstant.WXReceiveMsgCodeEnum type
            , WxRespConstant.WXReceiveMsgCodeOfAppEnum msgAppType) {
        if (type == null) return null;
        return switch (type) {
            case MSGTYPE_TEXT     -> new TextMessage();
            case MSGTYPE_IMAGE     -> new ImageMessage();
            case MSGTYPE_VOICE    -> new VoiceMessage();
            case MSGTYPE_VERIFYMSG -> new ContactsCardMessage();
            case MSGTYPE_SHARECARD    -> new ContactsCardMessage();
            case MSGTYPE_MAP -> new MapMessage();
            case MSGTYPE_MICROVIDEO,MSGTYPE_VIDEO  -> new VideoMessage();
            case MSGTYPE_EMOTICON    -> new EmoticonMessage();
            case MSGTYPE_APP    -> switch (msgAppType) {
                 case LINK -> new LinkOfAppMessage();
                 case PROGRAM -> new ProgramOfAppMessage();
                 case MUSIC -> new MusicOfAppMessage();
                 case PICTURE -> new PictureOfAppMessage();
                 case TRANSFER -> new TransferOfAppMessage();
                 case FILE ->  new FileOfAppMessage();
                default -> new LinkOfAppMessage();
            };
            case MSGTYPE_SYS -> new SystemMessage();
            case MSGTYPE_RECALLED -> new RecalledMessage();
            default    -> null;
        };
    }

    // ==================== 通用字段填充 ====================

    private static void fillCommon(Message m, AddMsgList msg) {
        boolean isFromSelf = msg.getFromUserName().endsWith(Core.getUserName());
        boolean isToSelf = msg.getToUserName().endsWith(Core.getUserName());

        m.setId(UUID.randomUUID().toString().replace("-", ""));
        m.setMsgId(msg.getMsgId());
        m.setMsgType(msg.getMsgType());
        m.setMsgDesc(WxRespConstant.WXReceiveMsgCodeEnum
                .getByCode(msg.getMsgType()).getDesc());
        m.setContent(msg.getContent());
        m.setOriContent(msg.getOriContent());
        m.setContentMap(msg.getContentMap());
        m.setCreateTime(LocalDateTime.now());
        m.setMessageTime(LocalDateTime.now());
        m.setProgress(100);

        // 发送者
        m.setFromUsername(msg.getFromUserName());
        m.setFromNickname(isFromSelf
                ? Core.getNickName()
                : ContactsTools.getContactNickNameByUserName(msg.getFromUserName()));
        m.setFromRemarkname(isFromSelf
                ? Core.getNickName()
                : ContactsTools.getContactRemarkNameByUserName(msg.getFromUserName()));

        // 群聊上下文属性
        boolean isGroup = msg.isGroupMsg();
        boolean fromOther = !msg.getFromUserName().equals(Core.getUserName());
        if (isGroup && fromOther) {
            m.setFromMemberOfGroupUsername(msg.getMemberName());
            m.setFromMemberOfGroupNickname(ContactsTools.getMemberNickNameOfGroup(
                    msg.getFromUserName(), msg.getMemberName()));
            m.setFromMemberOfGroupDisplayname(ContactsTools.getMemberDisplayNameOfGroup(
                    msg.getFromUserName(), msg.getMemberName()));
        }

        // 接收者
        m.setToUsername(msg.getToUserName());
        m.setToNickname(isToSelf
                ? Core.getNickName()
                : ContactsTools.getContactNickNameByUserName(msg.getToUserName()));
        m.setToRemarkname(isToSelf
                ? Core.getNickName()
                : ContactsTools.getContactRemarkNameByUserName(msg.getToUserName()));

        m.setIsSend(isFromSelf);

        m.setResponse(JSON.toJSONString(WebWXSendMsgResponse.builder()
                .BaseResponse(WebWXSendMsgResponse.BaseResponse.builder().Ret(0).build())
                .LocalID(msg.getMsgId())
                .MsgID(msg.getNewMsgId() + "").build()));
        m.setMsgJson(JSON.toJSONString(msg));
        // 子类专属字段由各自的 fillSubtypeFields 填充（多态）
        if (m.getFromUsername().startsWith("@@") || m.getToUsername().startsWith("@@")) {
            m.setGroup(true);
        }else{
            m.setGroup(false);
        }
        //显示的名称
        if (m.isGroup()) {
            //如果是群则显示群成员名称
            m.setPlainName(m.getFromMemberOfGroupDisplayname());
        } else {
            m.setPlainName(ContactsTools.getContactDisplayNameByUserName(m.getFromUsername()));
        }
    }



}
