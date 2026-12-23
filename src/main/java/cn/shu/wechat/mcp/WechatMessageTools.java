package cn.shu.wechat.mcp;

import cn.shu.wechat.api.ContactsTools;
import cn.shu.wechat.api.MessageTools;
import cn.shu.wechat.constant.WxReqParamsConstant;
import cn.shu.wechat.constant.WxRespConstant;
import cn.shu.wechat.core.Core;
import cn.shu.wechat.dto.response.msg.send.WebWXSendMsgResponse;
import cn.shu.wechat.entity.Contacts;
import cn.shu.wechat.entity.Message;
import cn.shu.wechat.entity.subtype.TextMessage;
import cn.shu.wechat.entity.subtype.VoiceMessage;
import cn.shu.wechat.entity.subtype.app.FileOfAppMessage;
import cn.shu.wechat.mapper.MessageMapper;
import dev.langchain4j.agent.tool.P;
import jakarta.annotation.Resource;
import lombok.extern.log4j.Log4j2;
import org.apache.commons.lang3.StringUtils;
import org.springframework.ai.tool.annotation.Tool;
import org.springframework.ai.tool.annotation.ToolParam;
import org.springframework.stereotype.Component;

import java.io.File;
import java.lang.reflect.Field;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 微信消息发送工具。
 * 同一套方法同时注册到两处：
 * ① MCP 服务端（Spring AI {@link Tool}），供外部 MCP 客户端调用；
 * ② langchain4j 工具（{@link dev.langchain4j.agent.tool.Tool}），供 @机器人 时喂给大模型。
 *
 * @author 舒新胜
 */
@Log4j2
@Component
public class WechatMessageTools {

    /**
     * 通过工具发送的文本消息，末尾统一追加该标记，便于接收方区分 AI 自动回复
     */
    private static final String AI_REPLY_SUFFIX = "\n【本消息由AI生成并由对方确认后自动发送】";

    /**
     * 单次查询历史消息的最大条数，避免返回内容过大
     */
    private static final int MAX_HISTORY_MESSAGE_COUNT = 100;

    /**
     * 历史消息时间展示格式
     */
    private static final DateTimeFormatter HISTORY_TIME_FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    @Resource
    private MessageMapper messageMapper;

    /**
     * 向指定联系人或群聊发送文本消息
     *
     * @param to      接收对象：备注名、群名称或微信 UserName
     * @param content 文本内容
     * @return 执行结果说明
     */
    @Tool(name = "sendTextMessage", description = "向指定微信联系人或群聊发送一条文本消息，接收对象可用备注名、群名称或以@或@开头的微信用户唯一i，发送内容末尾会自动追加【AI自动回复】标记")
    @dev.langchain4j.agent.tool.Tool("向指定微信联系人或群聊发送一条文本消息，接收对象可用备注名、群名称或以@或@开头的微信用户唯一i，发送内容末尾会自动追加【AI自动回复】标记")
    public String sendTextMessage(
            @ToolParam(description = "接收对象：联系人备注名、群名称或以@或@开头的微信用户唯一id") String to,
            @ToolParam(description = "消息内容") String content) {
        return sendText(to, content);
    }

    /**
     * 向指定联系人或群聊发送本地图片
     *
     * @param to        接收对象：备注名、群名称或微信 UserName
     * @param imagePath 本地图片绝对路径
     * @return 执行结果说明
     */
    @Tool(name = "sendImageMessage", description = "向指定微信联系人或群聊发送本地图片，接收对象可用备注名、群名称或以@或@开头的微信用户唯一i，发送后会补发一条【AI自动回复】文本")
    @dev.langchain4j.agent.tool.Tool("向指定微信联系人或群聊发送本地图片，接收对象可用备注名、群名称或以@或@开头的微信用户唯一i，发送后会补发一条【AI自动回复】文本")
    public String sendImageMessage(
            @ToolParam(description = "接收对象：联系人备注名、群名称或以@或@开头的微信用户唯一i") String to,
            @ToolParam(description = "本地图片文件的绝对路径") String imagePath) {
        String userName = resolveUserName(to);
        if (userName == null) {
            return notFound(to);
        }
        if (imagePath == null || !new File(imagePath).isFile()) {
            return "发送失败：图片文件不存在 " + imagePath;
        }
        Message message = MessageTools.toPicMessage(imagePath, userName);
        if (message == null) {
            return "发送失败：无法解析图片 " + imagePath;
        }
        return sendWithAiReplyMark(message, "图片已发送给「" + to + "」", userName);
    }

    /**
     * 向指定联系人或群聊发送本地文件（图片自动走图片消息，其它类型走文件消息）
     *
     * @param to       接收对象：备注名、群名称或微信 UserName
     * @param filePath 本地文件绝对路径
     * @return 执行结果说明
     */
    @Tool(name = "sendFileMessage", description = "向指定微信联系人或群聊发送本地文件，图片会自动按图片消息发送，接收对象可用备注名、群名称或以@或@开头的微信用户唯一i，发送后会补发一条【AI自动回复】文本")
    @dev.langchain4j.agent.tool.Tool("向指定微信联系人或群聊发送本地文件，图片会自动按图片消息发送，接收对象可用备注名、群名称或以@或@开头的微信用户唯一i，发送后会补发一条【AI自动回复】文本")
    public String sendFileMessage(
            @ToolParam(description = "接收对象：联系人备注名、群名称或以@或@开头的微信用户唯一i") String to,
            @ToolParam(description = "本地文件的绝对路径") String filePath) {
        String userName = resolveUserName(to);
        if (userName == null) {
            return notFound(to);
        }
        File file = filePath == null ? null : new File(filePath);
        if (file == null || !file.isFile()) {
            return "发送失败：文件不存在 " + filePath;
        }
        String fileName = file.getName();
        if (isImage(fileName)) {
            Message imageMessage = MessageTools.toPicMessage(file.getAbsolutePath(), userName);
            return imageMessage == null
                    ? "发送失败：无法解析图片 " + filePath
                    : sendWithAiReplyMark(imageMessage, "图片已发送给「" + to + "」", userName);
        }
        Message fileMessage = FileOfAppMessage.builder()
                .id(MessageTools.randomMessageId())
                .msgType(WxRespConstant.WXReceiveMsgCodeEnum.MSGTYPE_APP.getCode())
                .appMsgType(WxRespConstant.WXReceiveMsgCodeOfAppEnum.FILE.getType())
                .filePath(file.getAbsolutePath())
                .fileSize(file.length())
                .fileName(fileName)
                .desc(fileName)
                .toUsername(userName)
                .build();
        return sendWithAiReplyMark(fileMessage, "文件「" + fileName + "」已发送给「" + to + "」", userName);
    }

    /**
     * 查询与指定联系人或群聊的历史消息记录。
     * 按消息时间倒序返回，图片、语音等非文本消息以占位符表示。
     *
     * @param name    聊天对象：备注名、群名称或微信 UserName
     * @param count 查询条数，取值范围 1-100
     * @return 历史消息文本，查询失败时返回失败原因
     */
    @Tool(name = "queryHistoryMessages", description = "查询与指定微信联系人或群聊的历史消息记录，按时间倒序返回，接收对象可用备注名、群名称或以@或@开头的微信用户唯一i，图片/语音等非文本消息以占位符表示")
    public List<Map<String, Object>> queryHistoryMessages(
            @ToolParam(description = "聊天对象：联系人备注名、群名称或以@或@开头的微信用户唯一i") String name,
            @ToolParam(description = "查询的消息条数，取值范围 1-100") int count) {
        String userName = resolveUserName(name);
        if (userName == null) {
            return List.of();
        }
        Contacts contacts = Core.getMemberMap().get(userName);
        String remarkName = ContactsTools.getContactRemarkNameByUserName(contacts);
        String nickName = ContactsTools.getContactNickNameByUserName(contacts);
        int limit = Math.clamp(count, 1, MAX_HISTORY_MESSAGE_COUNT);
        List<Message> messages;
        try {
            messages = messageMapper.selectByPageAi(0, limit, userName, remarkName, nickName, null);
        } catch (Exception e) {
            log.error("查询历史消息失败", e);
            return List.of();
        }
        if (messages == null || messages.isEmpty()) {
            return List.of();
        }

            List<Map<String, Object>> list = messages.stream().map(e -> {
                Map<String, Object> map = new HashMap<>();
                map.put("消息类型描述", e.getMsgDesc());
                map.put("发送时间", e.getCreateTime());
                try {
                    Field filePath = e.getClass().getDeclaredField("filePath");
                    filePath.setAccessible(true);
                    Object value = filePath.get(e);
                    map.put("附件消息文件路径", value);
                } catch (NoSuchFieldException | IllegalAccessException ex) {

                }

                map.put("消息内容", e instanceof VoiceMessage && StringUtils.isNotEmpty(((VoiceMessage) e).getVoiceText())
                        ? ((VoiceMessage) e).getVoiceText() : e.getPlaintext());

                map.put("发送方名称", Core.getUserName().equals(e.getFromUsername())||Core.getUserName().equals(e.getFromMemberOfGroupUsername()) ? "我" : (StringUtils.isNotEmpty(e.getFromMemberOfGroupDisplayname()) ? e.getFromMemberOfGroupDisplayname()
                                                                                               : (StringUtils.isNotEmpty(e.getFromMemberOfGroupNickname()) ? e.getFromMemberOfGroupNickname() :
                                                                                                  (StringUtils.isNotEmpty(e.getFromRemarkname()) ? e.getFromRemarkname() : e.getFromNickname()))));
                map.put("接收方名称", Core.getUserName().equals(e.getToUsername()) ? "我" : (StringUtils.isNotEmpty(e.getToRemarkname()) ? e.getToRemarkname() : e.getToNickname()));
                return map;


            }).toList();
            return list;

//        StringBuilder builder = new StringBuilder();
//        builder.append("与「").append(to).append("」的历史消息（按时间倒序，共 ")
//                .append(messages.size()).append(" 条）：");
//        for (Message message : messages) {
//            builder.append("\n").append(formatHistoryMessage(message));
//        }
    }
    /**
     * 根据联系人名称前缀或后缀搜索联系人。
     *
     * @param keyword   匹配关键词
     * @param matchType 匹配方式：PREFIX 前缀匹配，SUFFIX 后缀匹配
     * @return 匹配到的联系人列表
     */
    @Tool(
            name = "searchContactsByNamePattern",
            description = "根据联系人名称前缀或后缀搜索微信联系人。支持PREFIX前缀匹配和SUFFIX后缀匹配。例如搜索名称以张开头的联系人，使用PREFIX；搜索名称以总结尾的联系人，使用SUFFIX。匹配联系人备注名、显示名称和昵称，返回所有符合条件的联系人及其微信UserName。"
    )
    @dev.langchain4j.agent.tool.Tool(
            "根据联系人名称前缀或后缀搜索微信联系人，支持PREFIX前缀匹配和SUFFIX后缀匹配，返回所有匹配联系人@开头的ID列表。"
    )
    public List<String> searchContactsByNamePattern(
            @ToolParam(description = "联系人名称匹配关键词") String keyword,
            @ToolParam(description = "匹配方式：PREFIX表示前缀匹配，SUFFIX表示后缀匹配") String matchType) {

        if (StringUtils.isBlank(keyword)) {
            return List.of();
        }

        String pattern = keyword.trim();
        String type = StringUtils.upperCase(StringUtils.trim(matchType));

        if (!"PREFIX".equals(type) && !"SUFFIX".equals(type)) {
            return List.of();
        }

        List<String> results = new ArrayList<>();

        for (Contacts contacts : Core.getMemberMap().values()) {

            if (contacts == null
                    || StringUtils.isBlank(contacts.getUsername())
                    || contacts.getUsername().equals(Core.getUserName())) {
                continue;
            }

            String userName = contacts.getUsername();

            String remarkName =
                    ContactsTools.getContactRemarkNameByUserName(contacts);

            String displayName =
                    ContactsTools.getContactDisplayNameByUserName(contacts);

            String nickName =
                    ContactsTools.getContactNickNameByUserName(contacts);

            boolean matched = matchesNamePattern(remarkName, pattern, type)
                    || matchesNamePattern(displayName, pattern, type)
                    || matchesNamePattern(nickName, pattern, type);

            if (!matched) {
                continue;
            }



            results.add(userName);
        }

        return results;
    }

    /**
     * 判断联系人名称是否符合前缀或后缀匹配条件。
     */
    private boolean matchesNamePattern(
            String name, String pattern, String matchType) {

        if (StringUtils.isBlank(name)) {
            return false;
        }

        String target = name.trim();

        return "PREFIX".equals(matchType)
                ? StringUtils.startsWithIgnoreCase(target, pattern)
                : StringUtils.endsWithIgnoreCase(target, pattern);
    }
    /**
     * 单条历史消息格式：时间 发送方：内容
     */
    private String formatHistoryMessage(Message message) {
        LocalDateTime time = message.getMessageTime() != null ? message.getMessageTime() : message.getCreateTime();
        return (time == null ? "" : time.format(HISTORY_TIME_FORMATTER))
                + " " + historySender(message)
                + "：" + historyContent(message);
    }

    /**
     * 历史消息发送方：本人发送显示「我」，群聊优先取群成员显示名
     */
    private String historySender(Message message) {
        if (Boolean.TRUE.equals(message.getIsSend())) {
            return "我";
        }
        if (StringUtils.isNotBlank(message.getFromMemberOfGroupDisplayname())) {
            return message.getFromMemberOfGroupDisplayname();
        }
        if (StringUtils.isNotBlank(message.getFromMemberOfGroupNickname())) {
            return message.getFromMemberOfGroupNickname();
        }
        if (StringUtils.isNotBlank(message.getFromRemarkname())) {
            return message.getFromRemarkname();
        }
        if (StringUtils.isNotBlank(message.getFromNickname())) {
            return message.getFromNickname();
        }
        return "未知发送方";
    }

    /**
     * 历史消息内容：语音优先取转写文本，其次取纯文本，最后用消息描述占位
     */
    private String historyContent(Message message) {
        if (message instanceof VoiceMessage voice && StringUtils.isNotBlank(voice.getVoiceText())) {
            return voice.getVoiceText();
        }
        if (StringUtils.isNotBlank(message.getPlaintext())) {
            return message.getPlaintext();
        }
        if (StringUtils.isNotBlank(message.getMsgDesc())) {
            return message.getMsgDesc();
        }
        return "[消息]";
    }

    private String sendText(String to, String content) {
        String userName = resolveUserName(to);
        if (userName == null) {
            return notFound(to);
        }
        if (content == null || content.isBlank()) {
            return "发送失败：消息内容不能为空";
        }
        Message message = TextMessage.builder()
                .content(withAiReplySuffix(content))
                .msgType(WxReqParamsConstant.WXSendMsgCodeEnum.TEXT.getCode())
                .toUsername(userName)
                .build();
        return send(message, "消息已发送给「" + to + "」");
    }

    /**
     * 文本末尾追加 AI 自动回复标记，避免大模型自己已经带上导致重复
     */
    private String withAiReplySuffix(String content) {
        String text = content.stripTrailing();
        if (text.endsWith(AI_REPLY_SUFFIX)) {
            return text;
        }
        return text + AI_REPLY_SUFFIX;
    }

    /**
     * 图片、文件等非文本消息没有正文，发送成功后补发一条 【AI自动回复】 文本消息，便于接收方识别
     */
    private String sendWithAiReplyMark(Message message, String successMessage, String userName) {
        String result = send(message, successMessage);
        if (!successMessage.equals(result)) {
            return result;
        }
        Message markMessage = TextMessage.builder()
                .content(AI_REPLY_SUFFIX)
                .msgType(WxReqParamsConstant.WXSendMsgCodeEnum.TEXT.getCode())
                .toUsername(userName)
                .build();
        String markSuccess = "【AI自动回复】标记已补发";
        String markResult = send(markMessage, markSuccess);
        return markSuccess.equals(markResult)
                ? successMessage
                : successMessage + "，但【AI自动回复】标记补发失败：" + markResult;
    }

    /**
     * 统一发送并校验返回码，不抛异常，失败原因直接作为工具结果返回
     */
    private String send(Message message, String successMessage) {
        if (Core.getUserName() == null) {
            return "发送失败：微信尚未登录";
        }
        try {
            WebWXSendMsgResponse response = MessageTools.sendMsgByUserId(message);
            if (response == null || response.getBaseResponse() == null) {
                return "发送失败：无响应";
            }
            if (response.getBaseResponse().getRet() != 0) {
                return "发送失败：" + response.getBaseResponse().getErrMsg();
            }
            return successMessage;
        } catch (Exception e) {
            log.error("微信消息发送失败", e);
            return "发送失败：" + e.getMessage();
        }
    }

    private String notFound(String to) {
        return "发送失败：未找到「" + to + "」，可用联系人备注名、群名称或微信UserName";
    }

    /**
     * 解析接收对象：UserName 直接使用，否则按备注名匹配，未命中时按显示名（昵称/群名）兜底
     */
    private String resolveUserName(String to) {
        if (to == null || to.isBlank()) {
            return null;
        }
        String target = to.trim();
        if (Core.getMemberMap().containsKey(target)) {
            return target;
        }
        String matched = null;
        for (Contacts contacts : Core.getMemberMap().values()) {
            if (contacts == null || contacts.getUsername() == null
                    || contacts.getUsername().equals(Core.getUserName())) {
                continue;
            }
            String remark = ContactsTools.getContactRemarkNameByUserName(contacts);
            if (remark != null && remark.trim().equals(target)) {
                return contacts.getUsername();
            }
            if (matched == null) {
                String displayName = ContactsTools.getContactDisplayNameByUserName(contacts);
                if (displayName != null && displayName.trim().equals(target)) {
                    matched = contacts.getUsername();
                }
            }
        }
        return matched;
    }

    private boolean isImage(String fileName) {
        int index = fileName.lastIndexOf('.');
        if (index < 0) {
            return false;
        }
        String extension = fileName.substring(index + 1).toLowerCase();
        return switch (extension) {
            case "jpg", "jpeg", "png", "gif", "bmp", "webp" -> true;
            default -> false;
        };
    }
}