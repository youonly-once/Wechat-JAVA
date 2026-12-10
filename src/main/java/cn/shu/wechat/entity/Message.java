package cn.shu.wechat.entity;

import cn.shu.wechat.typehandler.LocalDateTimeTextHandler;
import cn.shu.wechat.typehandler.MapToJsonTypeHandler;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.Map;

/**
 * 消息实体类
 * 存储所有类型的聊天消息（文本、图片、语音、视频、文件等）的完整信息
 *
 * @作者 舒新胜
 * @项目 AutoWechat
 * @创建时间 8/7/2021 12:31
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@TableName("message")
public class Message implements Comparable<Message> {

    /**
     * 消息唯一主键ID（UUID生成）
     * 数据库主键，用于去重和精确查询
     */
    @TableId
    private String id;

    /**
     * 微信原始消息ID（MsgId）
     * 微信服务端分配的自增消息序号，同一对话内递增
     */
    @TableField("msg_id")
    private String msgId;

    /**
     * 是否为群聊消息
     * 注意：该字段不持久化到数据库，运行时根据 fromUsername 是否包含 @chatroom 动态判断
     */
    @TableField(exist = false)
    private boolean isGroup;

    /**
     * 消息类型（对应微信 MessageType 枚举）
     * 常见值：1-文本 3-图片 34-语音 42-视频 47-表情 49-链接/小程序 50-语音视频通话 10000-撤回提示
     */
    @TableField("msg_type")
    private Integer msgType;

    /**
     * 应用消息子类型（msgType=49 时有效）
     * 如公众号文章、小程序卡片、分享链接等的具体分类标识
     */
    @TableField("app_msg_type")
    private Integer appMsgType;

    /**
     * 消息描述/摘要
     * 非文本消息的简要说明，如图片消息显示"[图片]"、语音消息显示"[语音]"
     */
    @TableField("msg_desc")
    private String msgDesc;

    /**
     * 记录消息入库时间
     * 注意：与 messageTime 区分，messageTime 是微信服务端的消息发送时间
     */
    @TableField(value = "create_time", typeHandler = LocalDateTimeTextHandler.class)
    private LocalDateTime createTime;

    /**
     * 明文消息内容
     * 加密消息解密后的纯文本，文本消息直接使用 content 字段
     */
    @TableField("plaintext")
    private String plaintext;

    /**
     * 消息是否已删除
     * true-已删除（逻辑删除） false-有效消息
     */
    @TableField("deleted")
    private boolean deleted = false;

    /**
     * 消息内容主体
     * 文本消息存储文字内容；图片/视频等存储媒体URL或本地路径；链接消息存储HTML片段
     */
    @TableField("content")
    private String content;

    /**
     * 原始消息内容（未解析）
     * 微信返回的原始 XML/JSON 字符串，用于调试和容错解析
     */
    @TableField("ori_content")
    private String oriContent;

    /**
     * 资源文件本地保存路径
     * 图片/视频/语音/文件等下载后的本地绝对路径
     */
    @TableField("file_path")
    private String filePath;

    /**
     * 消息原始 JSON 结构
     * 完整的 AppMsg 或 Msg 节点 JSON，包含标题、URL、缩略图等结构化信息
     */
    @TableField("msg_json")
    private String msgJson;

    /**
     * 发送者微信号（UserName）
     * 单聊时为对方微信号，群聊时为群聊ID（@chatroom 结尾）
     */
    @TableField("from_username")
    private String fromUsername;

    /**
     * 发送者备注名
     * 联系人列表中设置的备注，未设置则为 null
     */
    @TableField("from_remarkname")
    private String fromRemarkname;

    /**
     * 发送者昵称
     * 微信原始昵称，群消息时为群昵称（若有）或个人昵称
     */
    @TableField("from_nickname")
    private String fromNickname;

    /**
     * 群聊中实际发言成员的微信号
     * 仅群聊消息有效，单聊场景下为 null
     */
    @TableField("from_member_of_group_username")
    private String fromMemberOfGroupUsername;

    /**
     * 群聊中实际发言成员的昵称
     * 优先使用群昵称，若无则使用个人昵称
     */
    @TableField("from_member_of_group_nickname")
    private String fromMemberOfGroupNickname;

    /**
     * 群聊中实际发言成员的群内显示名（DisplayName）
     * 群名片设置的名称，优先级高于昵称
     */
    @TableField("from_member_of_group_displayname")
    private String fromMemberOfGroupDisplayname;

    /**
     * 接收者微信号
     * 单聊时为对方微信号（本人发送时为对方，对方发送时为本机）；群聊时等同 fromUsername
     */
    @TableField("to_username")
    private String toUsername;

    /**
     * 接收者备注名
     */
    @TableField("to_remarkname")
    private String toRemarkname;

    /**
     * 接收者昵称
     */
    @TableField("to_nickname")
    private String toNickname;

    /**
     * 是否是本人发送的消息
     * true-本人发送 false-对方发来
     */
    @TableField("is_send")
    private Boolean isSend;

    /**
     * 缩略图路径（小图）
     * 图片/视频消息的缩略图本地路径或远程URL
     */
    @TableField("slave_path")
    private String slavePath;


    /**
     * 消息发送结果
     * 存储发送消息接口的响应内容，成功时通常为 "ok" 或 null
     */
    @TableField("response")
    private String response;

    /**
     * 视频时长（秒）
     * 视频消息的播放长度
     */
    @TableField("play_length")
    private Long playLength;

    /**
     * 缩略图高度（像素）
     */
    @TableField("img_height")
    private Integer imgHeight;

    /**
     * 缩略图宽度（像素）
     */
    @TableField("img_width")
    private Integer imgWidth;

    /**
     * 语音时长（毫秒）
     * 语音消息的录音长度
     */
    @TableField("voice_length")
    private Long voiceLength;

    /**
     * 语音转文字结果
     * 语音消息经语音识别后得到的文本内容，null 表示未转写或转写失败
     */
    @TableField("voice_text")
    private String voiceText;

    /**
     * 原始文件名
     * 文件类消息（msgType=49）的原始文件名
     */
    @TableField("file_name")
    private String fileName;

    /**
     * 文件大小（字节）
     */
    @TableField("file_size")
    private Long fileSize;

    /**
     * 微信服务端的消息发送时间
     * 与 createTime（入库时间）区分，用于消息排序和时间间隔判断
     */
    @TableField(value = "message_time", typeHandler = LocalDateTimeTextHandler.class)
    private LocalDateTime messageTime;

    /**
     * 上一条消息的时间（内存计算）
     * 注意：该字段不持久化到数据库，用于计算消息之间的时间间隔以决定是否显示时间戳
     */
    @TableField(exist = false)
    private LocalDateTime preMessageTime;

    /**
     * 链接/卡片消息的描述文本
     * AppMsg 中的 Des 字段，通常为公众号文章摘要或卡片说明
     */
    @TableField("desc")
    private String desc;

    /**
     * 链接/卡片消息的跳转URL
     */
    @TableField("url")
    private String url;

    /**
     * 链接/卡片消息的标题
     * AppMsg 中的 Title 字段
     */
    @TableField("title")
    private String title;

    /**
     * 链接/卡片消息的缩略图URL
     */
    @TableField("thumb_url")
    private String thumbUrl;

    /**
     * 来源图标URL（如公众号头像）
     */
    @TableField("source_icon_url")
    private String sourceIconUrl;

    /**
     * 来源名称（如公众号名称）
     */
    @TableField("source_name")
    private String sourceName;

    /**
     * 结构化内容 Map
     * 将 msgJson 解析为 Map 后的对象，便于业务层按 key 取值
     * 注意：使用 MapToJsonTypeHandler 序列化/反序列化
     */
    @TableField(value = "content_map", typeHandler = MapToJsonTypeHandler.class)
    private Map<String, Object> contentMap;

    /**
     * 是否已撤回
     * true-消息已被发送者撤回（显示"对方撤回了一条消息"）
     */
    @TableField("is_revoke")
    private boolean isRevoke;

    /**
     * 消息纯文本名称
     * 联系人卡片消息的联系人名称，或文件消息的文件名（不含扩展名）
     */
    @TableField("plain_name")
    private String plainName;

    /**
     * 下载/发送进度（0-100）
     * 默认100表示已完成，小于100表示正在下载或发送中
     */
    @TableField("progress")
    private int progress = 100;

    /**
     * 是否需要重发
     * 发送失败或网络异常时标记为 true，由重试机制扫描后重新发送
     */
    @TableField("is_need_to_resend")
    private boolean isNeedToResend;

    // ==================== 联系人卡片消息专属字段 ====================
    // 仅 msgType=49 且 AppMsgType 为联系人卡片时有值

    /**
     * 卡片中联系人的微信号
     */
    @TableField("contacts_user_name")
    private String contactsUserName;

    /**
     * 卡片中联系人的昵称
     */
    @TableField("contacts_nick_name")
    private String contactsNickName;

    /**
     * 卡片中联系人的ID（UserName）
     * 冗余字段，通常与 contactsUserName 相同
     */
    @TableField("contacts_id")
    private String contactsAlias;

    /**
     * 卡片中联系人性别
     * 1-男 2-女 0-未知
     */
    @TableField("contacts_sex")
    private Byte contactsSex;

    /**
     * 卡片中联系人省份
     */
    @TableField("contacts_province")
    private String contactsProvince;

    /**
     * 卡片中联系人城市
     */
    @TableField("contacts_city")
    private String contactsCity;

    /**
     * 卡片中联系人头像URL
     */
    @TableField("contacts_head_img_url")
    private String contactsHeadImgUrl;

    /**
     * 卡片中联系人的添加票据（ticket）
     * 用于点击卡片后发起添加好友请求
     */
    @TableField("contacts_ticket")
    private String contactsTicket;

    /**
     * 发送当前消息的线程ID
     * 注意：该字段不持久化到数据库，仅用于多线程发送时的日志追踪
     */
    @TableField(exist = false)
    private long threadId;

    @Override
    public int compareTo(Message o) {
        return this.getMessageTime().compareTo(o.getMessageTime());
    }
}
