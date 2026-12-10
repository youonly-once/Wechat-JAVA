package cn.shu.wechat.entity;

import cn.shu.wechat.dto.response.sync.AddMsgList;
import cn.shu.wechat.typehandler.LocalDateTimeTextHandler;
import cn.shu.wechat.typehandler.MapToJsonTypeHandler;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.experimental.SuperBuilder;

import java.time.LocalDateTime;
import java.util.Map;

/**
 * 消息实体类（单表继承根类）
 * <p>
 * 仅存储跨 <b>所有</b> 消息类型都共通的字段。
 * 类型专属字段已下沉到子类（ResourceMessage、AppMessage、ContactsCardMessage 等）。
 * <p>
 * 数据库：仍然是一张 message 表，各子类专属列对所有消息类型存在（空值或填充）。
 * ResultMap discriminator 自动按 msg_type 分发到对应子类实例。
 * <p>
 * 继承树概览：
 * <pre>
 * Message (本类 - 27 通用字段)
 * ├── ResourceMessage (+ filePath)
 * │   ├── MediaMessage (+ slavePath, imgHeight, imgWidth, thumbUrl)
 * │   │   ├── ImageMessage
 * │   │   └── VideoMessage (+ playLength)
 * │   │       └── MicroVideoMessage
 * │   ├── VoiceMessage (+ voiceLength, voiceText)
 * │   └── EmoticonMessage
 * ├── AppMessage (+ appMsgType, msgJson)
 * │   ├── FileMessage (+ fileName, fileSize, plainName, filePath)
 * │   ├── LinkMessage (+ desc, url, title, sourceName, sourceIconUrl, thumbUrl)
 * │   ├── TransferMessage
 * │   └── ProgramMessage
 * ├── ContactsCardMessage (+ contacts* 8 fields, thumbUrl)
 * ├── TextMessage (+ plaintext)
 * ├── LocationMessage
 * ├── SystemMessage
 * └── RecalledMessage
 * </pre>
 *
 * @作者 舒新胜
 * @项目 AutoWechat
 * @创建时间 8/7/2021 12:31
 */
@Data
@AllArgsConstructor
@SuperBuilder(builderMethodName = "")
@TableName("message")
public abstract class Message implements Comparable<Message> {

    protected Message(){

    }
    // ==================== 身份 / 元信息（所有类型通用） ====================

    /**
     * 消息唯一主键ID（UUID生成）
     */
    @TableId
    private String id;

    /**
     * 微信原始消息ID（MsgId），服务端分配的自增序号
     */
    @TableField("msg_id")
    private String msgId;

    /**
     * 消息类型（微信 MessageType 枚举）
     * discriminator 列：ResultMap 按此值分发到对应子类
     */
    @TableField("msg_type")
    private Integer msgType;

    /**
     * 消息描述/摘要（如 "[图片]"、"[语音]"）
     */
    @TableField("msg_desc")
    private String msgDesc;

    /**
     * 消息入库时间（本地接收时间）
     */
    @TableField(value = "create_time", typeHandler = LocalDateTimeTextHandler.class)
    private LocalDateTime createTime;

    /**
     * 消息是否已逻辑删除
     */
    @TableField("deleted")
    private boolean deleted = false;

    // ==================== 内容（所有类型通用） ====================

    /**
     * 消息内容主体（文本消息=正文，其他类型=XML片段或空）
     */
    @TableField("content")
    private String content;

    /**
     * 原始消息内容（未解析的 XML/JSON 字符串，用于调试和容错）
     */
    @TableField("ori_content")
    private String oriContent;

    /**
     * 结构化内容 Map（msgJson 解析后的对象，所有类型都可能有结构化节点）
     */
    @TableField(value = "content_map", typeHandler = MapToJsonTypeHandler.class)
    private Map<String, Object> contentMap;

    /**
     * 发送结果响应（sendMsg 接口的返回体 JSON）
     */
    @TableField("response")
    private String response;

    /**
     * 是否已被撤回
     */
    @TableField("is_revoke")
    private boolean isRevoke;

    /**
     * 下载/发送进度（0-100，默认100已完成）
     */
    @TableField("progress")
    private int progress = 100;

    @TableField("msg_json")
    private String msgJson;
    /**
     * 是否需要重发（发送失败标记）
     */
    @TableField("is_need_to_resend")
    private boolean isNeedToResend;

    // ==================== 发送者（所有类型通用） ====================

    @TableField("from_username")
    private String fromUsername;

    @TableField("from_remarkname")
    private String fromRemarkname;

    @TableField("from_nickname")
    private String fromNickname;

    /**
     * 群聊中实际发言成员的微信号（仅群聊有效，单聊为 null）
     * 注意：这是"聊天上下文"属性，不是"消息类型"属性 — 任何类型的消息都可能出现在群里
     */
    @TableField("from_member_of_group_username")
    private String fromMemberOfGroupUsername;

    @TableField("from_member_of_group_nickname")
    private String fromMemberOfGroupNickname;

    @TableField("from_member_of_group_displayname")
    private String fromMemberOfGroupDisplayname;

    // ==================== 接收者（所有类型通用） ====================

    @TableField("to_username")
    private String toUsername;

    @TableField("to_remarkname")
    private String toRemarkname;

    @TableField("to_nickname")
    private String toNickname;

    /**
     * true=本人发送，false=对方发来
     */
    @TableField("is_send")
    private Boolean isSend;

    // ==================== 时间 ====================

    /**
     * 微信服务端的消息发送时间（用于排序，与 createTime 入库时间区分）
     */
    @TableField(value = "message_time", typeHandler = LocalDateTimeTextHandler.class)
    private LocalDateTime messageTime;

    // ==================== 运行时字段（不持久化） ====================

    /**
     * 是否为群聊消息（运行时动态判断：fromUsername 包含 @chatroom）
     */
    @TableField(exist = false)
    private boolean isGroup;

    /**
     * 上一条消息时间（运行时计算，用于决定是否显示时间戳分隔）
     */
    @TableField(exist = false)
    private LocalDateTime preMessageTime;

    /**
     * 发送线程ID（运行时日志追踪）
     */
    @TableField(exist = false)
    private long threadId;

    private String plaintext;
    private String plainName;

    /**
     * 入站消息准备钩子
     * <p>
     * 子类 override 后，在 MsgCenter 接收新消息时由 {@link cn.shu.wechat.entity.subtype.MessageFactory#prepareIncoming}
     * 触发多态调用，用于完成类型专属的处理流水线（设 plaintext、下载资源、XML 解析等）。
     * <p>
     * 默认空实现 —— 通用类型（如 LocationMessage、SystemMessage）不需要额外处理。
     *
     * @param msg 原始 AddMsgList（微信返回的消息体，可被修改，如 setPlainText）
     * @param ctx 处理上下文（提供下载等能力）
     */
    public abstract void prepareIncoming(AddMsgList msg,
                                cn.shu.wechat.entity.subtype.IncomingContext ctx);


    @Override
    public int compareTo(Message o) {
        return this.getMessageTime().compareTo(o.getMessageTime());
    }
}
