package cn.shu.wechat.entity.subtype;

import cn.shu.wechat.api.ContactsTools;
import cn.shu.wechat.constant.WxRespConstant;
import cn.shu.wechat.core.Core;
import cn.shu.wechat.dto.response.msg.send.WebWXSendMsgResponse;
import cn.shu.wechat.dto.response.sync.AddMsgList;
import cn.shu.wechat.entity.Message;
import cn.shu.wechat.entity.subtype.app.*;
import cn.shu.wechat.utils.XmlStreamUtil;
import com.alibaba.fastjson.JSON;
import org.apache.commons.lang3.StringUtils;


import java.time.LocalDateTime;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;

/**
 * 消息实例工厂
 * <p>
 * 三个核心入口：
 * <ul>
 *   <li>{@link #prepareIncoming(AddMsgList)} — 入站消息预处理（多态分发到子类的 prepareIncoming 方法）</li>
 * </ul>
 */
public class MessageFactory {

    private MessageFactory() {}

    /**
     * 媒体文件 MD5 在消息内容 XML 中可能出现的位置（依据库中真实报文归纳）。
     * <p>
     * 图片：{@code <img md5="..">} 为节点属性；
     * 视频：{@code <videomsg md5="..">} 为节点属性；
     * 文件：{@code <appmsg><md5>..</md5></appmsg>} 多为 appmsg 的节点文本，少数版本放在 appattach 下。
     * 同一语义字段在不同版本可能是「节点文本」或「节点属性」，故两种形式都纳入尝试。
     * <p>
     * 注意：该值是微信侧的「内容指纹」，实测与本地落盘文件哈希并不一致
     * （图片 1/30、视频 md5 4/25、文件 26/30 相符），因此不能当作本地文件哈希使用；
     * 但复用判断的查询发生在下载之前，此时只有协议值可得，故入库统一以协议值为准。
     * 视频另有 newmd5 / rawmd5 两个字段，实测与落盘内容 0/25 相符，不采用。
     */
    private static final List<String> FILE_MD5_KEYS = List.of(
            "msg.img.attr.md5", "msg.img.md5",
            "msg.videomsg.attr.md5", "msg.videomsg.md5",
            "msg.appmsg.md5", "msg.appmsg.attr.md5",
            "msg.appmsg.appattach.md5", "msg.appmsg.appattach.attr.md5",
            "msg.appmsg.appattach.filemd5", "msg.appmsg.appattach.attr.filemd5");

    /**
     * 消息内容中 XML 的起始标记。
     * <p>
     * 群消息的 content 会带 "<发送者>:<br/>" 前缀（{@code groupMsgFormat} 只处理 {@code @@} 开头的会话，
     * {@code @chatroom} 的群不剥离），必须裁到 XML 起点才能解析。
     */
    private static final List<String> XML_START_MARKERS = List.of(
            "<?xml", "&lt;?xml", "<msg>", "&lt;msg&gt;", "<msg ", "&lt;msg ");
    public static String parseFileMd5(AddMsgList msg,String key) {

        Map<String, Object> contentMap = msg.getContentMap();
        if (contentMap == null) {
            String content = msg.getContent();
            if (StringUtils.isEmpty(content)) {
                return null;
            }
            String xml = stripToXml(content);
            //内容可能是原始 XML，也可能是入库形态的转义文本（&lt;msg&gt;），两种都要接受
            if (!xml.startsWith("<") && !xml.startsWith("&lt;")) {
                return null;
            }
            contentMap = XmlStreamUtil.toMap(xml);
            msg.setContentMap(contentMap);
        }


        if (StringUtils.isNotEmpty(key)) {
            return contentMap.get(key).toString();
        }
        for (String keyTemp : FILE_MD5_KEYS) {
            Object value = contentMap.get(keyTemp);
            if (value != null && !value.toString().isBlank()) {
                //MD5 十六进制大小写不承载语义，统一小写，避免同一文件因大小写不同而无法命中
                return value.toString().toLowerCase(Locale.ROOT);
            }
        }
        return null;
    }
    /**
     * 从消息内容 XML 中提取媒体文件 MD5
     * <p>
     * 提取结果同时写回 msg.contentMap，供后续处理复用，避免重复解析。
     *
     * @param msg 原始消息
     * @return 文件 MD5；内容不是 XML 或未携带 md5 时返回 {@code null}
     */
    public static String parseFileMd5(AddMsgList msg) {

        Map<String, Object> contentMap = msg.getContentMap();
        if (contentMap == null) {
            String content = msg.getContent();
            if (StringUtils.isEmpty(content)) {
                return null;
            }
            String xml = stripToXml(content);
            //内容可能是原始 XML，也可能是入库形态的转义文本（&lt;msg&gt;），两种都要接受
            if (!xml.startsWith("<") && !xml.startsWith("&lt;")) {
                return null;
            }
            contentMap = XmlStreamUtil.toMap(xml);
            msg.setContentMap(contentMap);
        }



        for (String key : FILE_MD5_KEYS) {
            Object value = contentMap.get(key);
            if (value != null && !value.toString().isBlank()) {
                //MD5 十六进制大小写不承载语义，统一小写，避免同一文件因大小写不同而无法命中
                return value.toString().toLowerCase(Locale.ROOT);
            }
        }
        return null;
    }

    /**
     * 裁掉 XML 起始标记之前的前缀噪音
     *
     * @param content 消息内容
     * @return 以 XML 起始标记开头的内容；未找到标记时原样返回
     */
    private static String stripToXml(String content) {
        String trimmed = content.trim();
        for (String marker : XML_START_MARKERS) {
            int idx = trimmed.indexOf(marker);
            if (idx == 0) {
                return trimmed;
            }
            if (idx > 0) {
                return trimmed.substring(idx);
            }
        }
        return trimmed;
    }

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


        Message m = instantiateByType(msg.getType(), msg.getAppMsgType(),msg);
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
            , int msgAppType,AddMsgList msg) {
        if (type == null) return null;
        return switch (type) {
            case MSGTYPE_STATUSNOTIFY ->switch (WxRespConstant.WXReceiveMsgStatusNotifyCodeEnum.getByCode(msg.getStatusNotifyCode())) {
                case READED, INITED, SYNC_CONV, ENTER_SESSION, QUIT_SESSION, DEFAULT ->
                        new SystemMessage(type.getDesc()+"："+WxRespConstant.WXReceiveMsgStatusNotifyCodeEnum.getByCode(msg.getStatusNotifyCode()).getDesc());
            };
            case MSGTYPE_TEXT     -> new TextMessage();
            case MSGTYPE_EMOTICON -> new EmoticonMessage();
            case MSGTYPE_IMAGE     -> new ImageMessage();
            case MSGTYPE_VOICE    -> new VoiceMessage();
            case MSGTYPE_MICROVIDEO,MSGTYPE_VIDEO  -> new VideoMessage();
            case MSGTYPE_SYS -> new SystemMessage();
            case MSGTYPE_RECALLED -> new RecalledMessage();
            case MSGTYPE_APP -> switch (WxRespConstant.WXReceiveMsgCodeOfAppEnum.getByCode(msgAppType)) {
                case FILE -> new FileOfAppMessage();
                case LINK -> new LinkOfAppMessage();
                case PROGRAM -> new ProgramOfAppMessage();
                case MUSIC -> new MusicOfAppMessage();
                case PICTURE -> new PictureOfAppMessage();
                case TRANSFER -> new TransferOfAppMessage();
                default -> new LinkOfAppMessage();
            };
            case MSGTYPE_VERIFYMSG, MSGTYPE_SHARECARD -> new ContactsCardMessage();
            case MSGTYPE_MAP -> new MapMessage();
            case MSGTYPE_LOCATION -> new LocationMessage();


            default    -> new LinkOfAppMessage();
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
        m.setGroup(isGroup);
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

        //显示的名称
        if (isGroup) {
            //如果是群则显示群成员名称
            m.setPlainName(m.getFromMemberOfGroupDisplayname());
        } else {
            m.setPlainName(ContactsTools.getContactDisplayNameByUserName(m.getFromUsername()));
        }
    }



}
