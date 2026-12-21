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
import cn.shu.wechat.entity.subtype.app.FileOfAppMessage;
import dev.langchain4j.agent.tool.P;
import lombok.extern.log4j.Log4j2;
import org.springframework.ai.tool.annotation.Tool;
import org.springframework.ai.tool.annotation.ToolParam;
import org.springframework.stereotype.Component;

import java.io.File;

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
     * 向指定联系人或群聊发送文本消息
     *
     * @param to      接收对象：备注名、群名称或微信 UserName
     * @param content 文本内容
     * @return 执行结果说明
     */
    @Tool(name = "sendTextMessage", description = "向指定微信联系人或群聊发送一条文本消息，接收对象可用备注名、群名称或微信UserName，发送内容末尾会自动追加【AI自动回复】标记")
    @dev.langchain4j.agent.tool.Tool("向指定微信联系人或群聊发送一条文本消息，接收对象可用备注名、群名称或微信UserName，发送内容末尾会自动追加【AI自动回复】标记")
    public String sendTextMessage(
            @ToolParam(description = "接收对象：联系人备注名、群名称或微信UserName") String to,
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
    @Tool(name = "sendImageMessage", description = "向指定微信联系人或群聊发送本地图片，接收对象可用备注名、群名称或微信UserName，发送后会补发一条【AI自动回复】文本")
    @dev.langchain4j.agent.tool.Tool("向指定微信联系人或群聊发送本地图片，接收对象可用备注名、群名称或微信UserName，发送后会补发一条【AI自动回复】文本")
    public String sendImageMessage(
            @ToolParam(description = "接收对象：联系人备注名、群名称或微信UserName") String to,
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
    @Tool(name = "sendFileMessage", description = "向指定微信联系人或群聊发送本地文件，图片会自动按图片消息发送，接收对象可用备注名、群名称或微信UserName，发送后会补发一条【AI自动回复】文本")
    @dev.langchain4j.agent.tool.Tool("向指定微信联系人或群聊发送本地文件，图片会自动按图片消息发送，接收对象可用备注名、群名称或微信UserName，发送后会补发一条【AI自动回复】文本")
    public String sendFileMessage(
            @ToolParam(description = "接收对象：联系人备注名、群名称或微信UserName") String to,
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