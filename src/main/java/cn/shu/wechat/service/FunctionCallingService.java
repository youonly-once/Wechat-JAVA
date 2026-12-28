package cn.shu.wechat.service;

import cn.shu.wechat.api.ContactsTools;
import cn.shu.wechat.api.MessageTools;
import cn.shu.wechat.constant.WxReqParamsConstant;
import cn.shu.wechat.constant.WxRespConstant;
import cn.shu.wechat.core.Core;
import cn.shu.wechat.dto.response.msg.send.WebWXSendMsgResponse;
import cn.shu.wechat.entity.Contacts;
import cn.shu.wechat.entity.Message;
import cn.shu.wechat.entity.Status;
import cn.shu.wechat.entity.subtype.TextMessage;
import cn.shu.wechat.entity.subtype.app.FileOfAppMessage;
import cn.shu.wechat.entity.subtype.VoiceMessage;
import cn.shu.wechat.mapper.MessageMapper;
import cn.shu.wechat.mapper.StatusMapper;
import cn.shu.wechat.mcp.WechatMessageTools;
import cn.shu.wechat.service.impl.IMsgHandlerFaceImpl;
import cn.shu.wechat.swing.panels.chat.ChatPanelContainer;
import cn.shu.wechat.utils.ChartUtil;
import com.alibaba.fastjson.JSON;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import dev.langchain4j.agent.tool.P;
import dev.langchain4j.agent.tool.ReturnBehavior;
import dev.langchain4j.agent.tool.Tool;
import jakarta.annotation.Resource;
import lombok.extern.log4j.Log4j2;
import org.apache.commons.lang3.StringUtils;
import org.springframework.beans.BeanUtils;
import org.springframework.stereotype.Component;

import java.util.*;
import java.util.function.Supplier;
import java.util.stream.Collectors;

@Log4j2
@Component
public class FunctionCallingService {

    @Resource
    private WechatMessageTools wechatMessageTools;
    private static final ThreadLocal<String> contextToUserName = new ThreadLocal<>();

    /**
     * 自动回复状态：1 开启，2 关闭
     */
    private static final short AUTO_REPLY_ON = 1;
    private static final short AUTO_REPLY_OFF = 2;

    /**
     * 防撤回状态：1 开启，2 关闭
     */
    private static final short PREVENT_UNDO_ON = 1;
    private static final short PREVENT_UNDO_OFF = 2;

    /**
     * 单次工具调用允许读取的最大消息条数，避免内存与上下文膨胀
     */
    private static final int MAX_MESSAGE_COUNT = 100;

    /**
     * 群成员属性：自然语言 -> 数据库字段
     */
    private static final Map<String, String> ATTRIBUTE_MAP_Z = Map.ofEntries(
            Map.entry("性别", "sex"),
            Map.entry("城市", "city"),
            Map.entry("省份", "province"),
            Map.entry("用户名", "username"),
            Map.entry("昵称", "nickname"),
            Map.entry("签名", "signature"),
            Map.entry("备注名", "remarkname"),
            Map.entry("群ID", "chatroomid"),
            Map.entry("状态", "status"),
            Map.entry("拼音全拼", "pyquanpin"),
            Map.entry("加密群ID", "encrychatroomid"),
            Map.entry("显示名", "displayname"),
            Map.entry("验证标志", "verifyflag"),
            Map.entry("统一好友", "unifriend"),
            Map.entry("联系人标志", "contactflag"),
            Map.entry("成员列表", "memberlist"),
            Map.entry("星标好友", "starfriend"),
            Map.entry("头像URL", "headimgurl"),
            Map.entry("应用账号标志", "appaccountflag"),
            Map.entry("成员数", "membercount"),
            Map.entry("备注首字母", "remarkpyinitial"),
            Map.entry("社交标志", "snsflag"),
            Map.entry("别名", "alias"),
            Map.entry("关键词", "keyword"),
            Map.entry("隐藏输入栏标志", "hideinputbarflag"),
            Map.entry("备注拼音全拼", "remarkpyquanpin"),
            Map.entry("用户ID", "uin"),
            Map.entry("群主ID", "owneruin"),
            Map.entry("是否群主", "isowner"),
            Map.entry("拼音首字母", "pyinitial"),
            Map.entry("票据", "ticket"),
            Map.entry("是否互为好友", "mutualCreate"),
            Map.entry("类型", "type"),
            Map.entry("是否联系人", "iscontacts"),
            Map.entry("头像图标", "avatarIcon"),
            Map.entry("群名称", "groupName")
    );

    Map<String, String> ATTRIBUTE_MAP_E = ATTRIBUTE_MAP_Z.entrySet().stream()
            .collect(Collectors.toMap(
                    Map.Entry::getValue,
                    Map.Entry::getKey
            ));

    @Resource
    private ChartUtil chartUtil;

    @Resource
    private MessageMapper messageMapper;

    @Resource
    private StatusMapper statusMapper;

    public static void setUserName(String userName) {
        contextToUserName.set(userName);
    }

    public static void clearUserName() {
        contextToUserName.remove();
    }

    @Tool(value = "显示当前会话可用的指令帮助信息", returnBehavior = ReturnBehavior.IMMEDIATE)
    public String showHelp() {
        return safeRun(() -> {
            String toUserName = contextToUserName.get();
            if (ContactsTools.isRoomContact(toUserName)) {
                return "【oauto/cauto】开启/关闭群消息自动回复(@我提问)\n"
                        + "【opundo/cpundo】开启/关闭群消息防撤回\n"
                        + "【ggr】群成员性别比例图\n"
                        + "【welo】开启新成员欢迎功能\n"
                        + "【welc】关闭新成员欢迎功能\n"
                        + "【gpr】群成员省市分布图\n"
                        + "【op/cp】开启/关闭全局个人用户消息自动回复\n"
                        + "【gma10】群成员活跃度TOP10\n"
                        + "【mf10】聊天消息关键词TOP10\n"
                        + "【mft10】聊天消息类型TOP10\n"
                        + "【{消息}&{时间(秒)}】延迟撤回\n";
            }
            return "【oauto/cauto】开启/关闭当前联系人自动回复\n"
                    + "【opundo/cpundo】开启/关闭当前联系人消息防撤回\n"
                    + "【op/cp】开启/关闭全局个人用户消息自动回复\n"
                    + "【welo】开启新成员欢迎功能\n"
                    + "【welc】关闭新成员欢迎功能\n"
                    + "【mf10】聊天消息关键词TOP10\n"
                    + "【gma10】活跃度TOP\n"
                    + "【updateinfo】好友属性更新次数排行\n"
                    + "【mft10】聊天消息类型TOP10\n"
                    + "【{消息}&{时间(秒)}】延迟撤回\n";
        });
    }

    @Tool(value = "开启或关闭当前会话的自动回复功能", returnBehavior = ReturnBehavior.IMMEDIATE)
    public String setAutoReply(@P("true 表示开启，false 表示关闭") boolean enable) {
        return safeRun(() -> {
            String toUserName = contextToUserName.get();
            String to = ContactsTools.getContactDisplayNameByUserName(toUserName);
            if (enable) {
                IMsgHandlerFaceImpl.autoChatUserNameList.add(to);
            } else {
                IMsgHandlerFaceImpl.autoChatUserNameList.remove(to);
            }

            Status build = Status.builder()
                    .name(to)
                    .autoStatus(enable ? AUTO_REPLY_ON : AUTO_REPLY_OFF)
                    .build();
            statusMapper.insertOrUpdateSelectiveForSqlite(build);

            refreshUndoAndAutoLabel(toUserName);
            return "已" + (enable ? "开启" : "关闭") + "【" + to + "】自动回复功能";
        });
    }

    @Tool(value = "开启或关闭本群的新成员入群欢迎功能，仅群聊有效", returnBehavior = ReturnBehavior.IMMEDIATE)
    public String setGroupWelcome(@P("true 表示开启，false 表示关闭") boolean enable) {
        return safeRun(() -> {
            String toUserName = contextToUserName.get();
            if (!ContactsTools.isRoomContact(toUserName)) {
                return "个人用户无需操作";
            }
            String to = ContactsTools.getContactDisplayNameByUserName(toUserName);
            Status build = Status.builder()
                    .name(to)
                    .key("welcome")
                    .value(String.valueOf(enable))
                    .build();
            statusMapper.insertOrUpdateSelectiveForSqlite(build);
            return "已" + (enable ? "开启" : "关闭") + "【" + to + "】新成员欢迎功能";
        });
    }

    @Tool(value = "开启或关闭当前会话的消息防撤回功能", returnBehavior = ReturnBehavior.IMMEDIATE)
    public String setPreventUndo(@P("true 表示开启，false 表示关闭") boolean enable) {
        return safeRun(() -> {
            String toUserName = contextToUserName.get();
            String to = ContactsTools.getContactDisplayNameByUserName(toUserName);
            if (ContactsTools.isRoomContact(toUserName)) {
                if (enable) {
                    IMsgHandlerFaceImpl.preventUndoMsgUserName.add(to);
                } else {
                    IMsgHandlerFaceImpl.preventUndoMsgUserName.remove(to);
                }
            } else {
                if (enable) {
                    IMsgHandlerFaceImpl.nonPreventUndoMsgUserName.remove(to);
                } else {
                    IMsgHandlerFaceImpl.nonPreventUndoMsgUserName.add(to);
                }
            }

            Status build = Status.builder()
                    .name(to)
                    .undoStatus(enable ? PREVENT_UNDO_ON : PREVENT_UNDO_OFF)
                    .build();
            statusMapper.insertOrUpdateSelectiveForSqlite(build);

            refreshUndoAndAutoLabel(toUserName);
            return "已" + (enable ? "开启" : "关闭") + "【" + to + "】防撤回功能";
        });
    }

    @Tool("统计当前会话消息中重复出现的内容及次数，返回数量最多的前n条内容与数量列表")
    public List<Map<String, Object>> countMessagesByContent(@P("要返回的统计列表数量，例如 10，默认传10") int n) {
        return safeRun(() -> {
            String userName = contextToUserName.get();
            String nickName = ContactsTools.getContactNickNameByUserName(userName);
            String remarkName = ContactsTools.getContactRemarkNameByUserName(userName);
            List<Map<String, Object>> mapsContent =
                    messageMapper.groupByContent(userName, nickName, remarkName, clampMessageCount(n));
            return mapsContent == null ? Collections.emptyList() : mapsContent;
        });
    }

    @Tool(value = "根据已统计好的消息重复次数绘制关键词柱状图并发送到当前会话", returnBehavior = ReturnBehavior.IMMEDIATE)
    public String generateContentCountChart(
            @P("按消息内容统计好的数量列表，JSON数组字符串，例如 [{\"content\":\"你好\",\"count\":10}]，来自 countMessagesByContent 工具的结果") String countGroupByContentJson) {
        return safeRun(() -> {
            List<Map<String, Object>> countGroupByContent = parseCountList(countGroupByContentJson);
            if (countGroupByContent == null || countGroupByContent.isEmpty()) {
                return "缺少统计数据，请先调用 countMessagesByContent 工具";
            }
            String toUserName = contextToUserName.get();
            String imgPath = chartUtil.makeWXGroupMessageTopFile(toUserName, countGroupByContent);
            MessageTools.sendMsgByUserId(MessageTools.toPicMessage(imgPath, toUserName));
            return "已生成聊天关键词图表";
        });
    }

    @Tool(value = "统计当前群聊的高频关键词并绘制TOP10柱状图发送到群聊", returnBehavior = ReturnBehavior.IMMEDIATE)
    public String generateKeywordTop10Chart() {
        return safeRun(() -> {
            String toUserName = contextToUserName.get();
            String imgPath = chartUtil.makeWXGroupMessageTopFile(toUserName);
            MessageTools.sendMsgByUserId(MessageTools.toPicMessage(imgPath, toUserName));
            return "已生成关键词TOP10图表";
        });
    }
    @Tool(value = "统计当前群聊各类消息类型的数量并生成TOP10图表发送到群聊", returnBehavior = ReturnBehavior.IMMEDIATE)
    public String generateMessageTypeTop10Chart() {
        return safeRun(() -> {
            String toUserName = contextToUserName.get();
            String imgPath = chartUtil.makeWXGroupMessageTypeTopFile(toUserName);

            MessageTools.sendMsgByUserId(MessageTools.toPicMessage(imgPath, toUserName));
            return "已生成消息类型TOP10图表";
        });
    }

    @Tool(value = "向当前会话发送“不要问了”语音消息，仅在请求人是你自己时使用", returnBehavior = ReturnBehavior.IMMEDIATE)
    public String sendDontAskVoice() {
        return safeRun(() -> {
            String toUserName = contextToUserName.get();
            MessageTools.sendMsgByUserId(FileOfAppMessage.builder()
                    .msgType(WxReqParamsConstant.WXSendMsgCodeEnum.VOICE.getCode())
                    .filePath("D:/weixin/MSGTYPE_VOICE/dont_ask.mp3")
                    .toUsername(toUserName)
                    .build());
            return "已发送语音消息";
        });
    }

    @Tool("按指定属性统计群成员数量分布，例如性别、城市、省份")
    public Map<String, Long> countGroupMembersByAttr(
            @P("要统计的属性名称，例如 sex（性别）、city（城市）、province（省份）") String attribute) {
        return safeRun(() -> {
            String attributeEn = resolveAttribute(attribute);
            if (attributeEn == null) {
                throw new IllegalArgumentException("不支持的属性：" + attribute
                        + "，支持的属性有：" + ATTRIBUTE_MAP_E.keySet() + " 或 " + ATTRIBUTE_MAP_E.values());
            }
            String toUserName = contextToUserName.get();
            Map<String, Long> countGroupByAttr = ContactsTools.getCountGroupByAttr(toUserName, attributeEn);
            return countGroupByAttr == null ? Collections.emptyMap() : countGroupByAttr;
        });
    }

    @Tool(value = "根据已统计好的数量生成群成员属性分布饼图并发送到群聊", returnBehavior = ReturnBehavior.IMMEDIATE)
    public String generateAttributeChartFromCount(
            @P("已经统计好的数量map，JSON对象字符串，key为属性名，value为数量，例如 {\"男\":15,\"女\":8}，来自 countGroupMembersByAttr 工具的结果") String attrCountJson,
            @P("要统计的属性名称，例如 sex（性别）、city（城市）、province（省份）") String attribute) {
        return safeRun(() -> {
            String attributeEn = resolveAttribute(attribute);
            if (attributeEn == null) {
                return "不支持的属性：" + attribute
                        + "，支持的属性有：" + ATTRIBUTE_MAP_Z.keySet() + " 或 " + ATTRIBUTE_MAP_Z.values();
            }
            Map<String, Long> attrCount = parseAttrCount(attrCountJson);
            if (attrCount == null || attrCount.isEmpty()) {
                return "缺少统计数据，请先调用 countGroupMembersByAttr 工具";
            }
            String toUserName = contextToUserName.get();
            Optional<String> pathOptional = "sex".equals(attributeEn)
                    ? chartUtil.makeContactsAttrPieChartAsPng(attrCount, toUserName, "sex", 960, 540)
                    : chartUtil.makeContactsAttrPieChartAsPng(toUserName, attributeEn, 1920, 1080);
            pathOptional.ifPresent(path -> MessageTools.sendMsgByUserId(MessageTools.toPicMessage(path, toUserName)));
            return pathOptional.map(path -> "生成【" + ATTRIBUTE_MAP_E.get(attributeEn) + "】分布图成功")
                    .orElse("生成【" + attributeEn + "】分布图失败");
        });
    }
    @Tool(value = "统计群成员指定属性的数量分布并生成饼图发送到群聊，例如性别比例、城市分布、省份统计", returnBehavior = ReturnBehavior.IMMEDIATE)
    public String generateAttributeChart(
            @P("要统计的属性名称，例如 sex（性别）、city（城市）、province（省份）") String attribute) {
        return safeRun(() -> {
            String attributeEn = resolveAttribute(attribute);
            if (attributeEn == null) {
                return "不支持的属性：" + attribute + "，支持的属性有："
                        + ATTRIBUTE_MAP_Z.keySet() + " 或 " + ATTRIBUTE_MAP_Z.values();
            }
            String toUserName = contextToUserName.get();
            Optional<String> pathOptional = "sex".equals(attributeEn)
                    ? chartUtil.makeContactsAttrPieChartAsPng(toUserName, "sex", 960, 540)
                    : chartUtil.makeContactsAttrPieChartAsPng(toUserName, attributeEn, 1920, 1080);
            pathOptional.ifPresent(path -> MessageTools.sendMsgByUserId(MessageTools.toPicMessage(path, toUserName)));

            return pathOptional.map(path -> "生成【" + ATTRIBUTE_MAP_E.get(attributeEn) + "】分布图成功")
                    .orElse("生成【" + attributeEn + "】分布图失败");
        });
    }
    @Tool(value = "把某条历史语音转发给指定联系人或群聊。msgIdS 必须来自 getRecentVoiceMessage 返回，不要自己编造",
            returnBehavior = ReturnBehavior.IMMEDIATE)
    public String getVoiceMessage(
            @P("语音消息ID,多值逗号拼接，来自 getRecentVoiceMessage") String msgIdS,
            @P("接收人：备注名、群名称或微信UserName") String toUser) {
        String s = wechatMessageTools.resolveUserName(toUser);
        if (StringUtils.isEmpty(s)) {
            return "联系人匹配失败，没找到"+toUser;
        }
        for (String msgId : msgIdS.split(",")) {
            Message message = messageMapper.selectByPrimaryKey(msgId);
            if (message instanceof VoiceMessage voiceMessage) {
                message.setFromUsername(Core.getUserName());
                message.setId(MessageTools.randomMessageId());
                message.setToUsername(s);
                voiceMessage.setFileName("来自"+(StringUtils.isNotEmpty(message.getFromRemarkname())?message.getFromRemarkname():message.getFromNickname())+"："+message.getPlaintext());
                WebWXSendMsgResponse webWXSendMsgResponse = MessageTools.sendMsgByUserId(message);
                if (StringUtils.isNotEmpty(voiceMessage.getVoiceText())){
                    TextMessage  textMessage = TextMessage.builder().msgType(WxRespConstant.WXReceiveMsgCodeEnum.MSGTYPE_TEXT.getCode())
                            .content("转文本："+voiceMessage.getVoiceText())
                            .plaintext(voiceMessage.getFileName())
                            .fromUsername(Core.getUserName())
                            .id(MessageTools.randomMessageId()).build();
                    MessageTools.sendMsgByUserId(textMessage);
                }

                if (webWXSendMsgResponse != null && webWXSendMsgResponse.getBaseResponse().getRet() == 0){
                }else{
                    throw new RuntimeException("发送失败");
                }
            }

        }
       return "";
    }
    @Tool(value = "查询历史语音消息")
    public String getRecentVoiceMessage(
            @P("查询数量") int count) {
        return safeRun(() -> {
            String toUserName = contextToUserName.get();
            Contacts contacts = Core.getMemberMap().get(toUserName);
            if (contacts == null) {
                throw new RuntimeException("没找到联系人");
            }
            String remarkName = ContactsTools.getContactRemarkNameByUserName(contacts);
            String nickName = ContactsTools.getContactNickNameByUserName(contacts);

            List<Message> messageList = messageMapper.selectByPageAi(
                    1, clampMessageCount(count), toUserName, remarkName, nickName, WxRespConstant.WXReceiveMsgCodeEnum.MSGTYPE_VOICE.getCode());

            if (messageList != null && !messageList.isEmpty()) {
                return messageList.stream().map(Message::getId).collect(Collectors.joining(","));
            }
            else {
                throw new RuntimeException("未找到聊天记录");
            }
        });
    }
    /**
     * 获取最近聊天记录，工具结果只能是文本，图片等非文本消息用占位符表示
     */
    @Tool("按时间倒序获取当前会话最近N条聊天记录，图片等非文本消息以占位符表示")
    public String getRecentChatMessages(
            @P("要获取的聊天条数，例如 20") int count) {
        return safeRun(() -> {
            String toUserName = contextToUserName.get();
            Contacts contacts = Core.getMemberMap().get(toUserName);
            if (contacts == null) {
                throw new RuntimeException("没找到联系人");
            }
            String remarkName = ContactsTools.getContactRemarkNameByUserName(contacts);
            String nickName = ContactsTools.getContactNickNameByUserName(contacts);

            List<Message> messageList = messageMapper.selectByPageAi(
                    1, clampMessageCount(count), toUserName, remarkName, nickName, null);
            if (messageList != null && !messageList.isEmpty()) {
                List<Map<String, Object>> list = messageList.stream().map(e -> {
                    Map<String, Object> map = new HashMap<>();
                    map.put("消息类型描述", e.getMsgDesc());
                    map.put("发送时间", e.getCreateTime());
                    map.put("消息内容", e instanceof VoiceMessage && StringUtils.isNotEmpty(((VoiceMessage)e).getVoiceText())
                            ?((VoiceMessage)e).getVoiceText():e.getPlaintext());

                    map.put("发送方名称", StringUtils.isNotEmpty(e.getFromMemberOfGroupDisplayname())?e.getFromMemberOfGroupDisplayname()
                            :(StringUtils.isNotEmpty(e.getFromMemberOfGroupNickname())?e.getFromMemberOfGroupNickname():
                              (StringUtils.isNotEmpty(e.getFromRemarkname())?e.getFromRemarkname():e.getFromNickname())));
                    map.put("接收方名称", StringUtils.isNotEmpty(e.getToRemarkname())?e.getToRemarkname():e.getToNickname());
                    return map;


                }).toList();
                return JSON.toJSONString(list);
            }
            else {
                throw new RuntimeException("未找到聊天记录");
            }
        });
    }

    private String formatMessage(Message message) {
        if (message.getMsgType() == null) {
            return null;
        }
        return switch (WxRespConstant.WXReceiveMsgCodeEnum.getByCode(message.getMsgType())) {
            case MSGTYPE_TEXT -> message.getPlaintext();
            case MSGTYPE_IMAGE -> "[图片]";
            case MSGTYPE_VOICE -> "[语音]";
            case MSGTYPE_VIDEO, MSGTYPE_MICROVIDEO -> "[视频]";
            case MSGTYPE_EMOTICON -> "[表情]";
            default -> null;
        };
    }

    /**
     * 属性名解析：支持中文名和英文字段名，不支持时返回 null
     */
    private String resolveAttribute(String attribute) {
        if (attribute == null) {
            return null;
        }
        String attributeEn = ATTRIBUTE_MAP_Z.get(attribute);
        if (attributeEn != null) {
            return attributeEn;
        }
        return ATTRIBUTE_MAP_Z.containsValue(attribute) ? attribute : null;
    }

    private int clampMessageCount(int count) {
        return Math.clamp(count, 1, MAX_MESSAGE_COUNT);
    }

    private void refreshUndoAndAutoLabel(String toUserName) {
        if (ChatPanelContainer.getContext().isCurrentRoom(toUserName)) {
            ChatPanelContainer.get(toUserName)
                    .getChatMessagePanel()
                    .getChatMessageEditorPanel()
                    .setUndoAndAutoLabel();
        }
    }

    /**
     * 统一异常处理：记录日志后抛出，由 langchain4j 把异常信息作为工具结果回传给模型
     */
    private <T> T safeRun(Supplier<T> supplier) {
        try {
            return supplier.get();
        } catch (Exception e) {
            log.error("工具调用失败: {}", e.getMessage(), e);
            throw new IllegalStateException("工具调用失败: " + e.getMessage(), e);
        }
    }

    private static final ObjectMapper OBJECT_MAPPER = new ObjectMapper();

    /**
     * 解析模型传入的统计结果 JSON 数组字符串，格式非法时返回 null
     */
    private List<Map<String, Object>> parseCountList(String json) {
        if (json == null || json.isBlank()) {
            return null;
        }
        try {
            return OBJECT_MAPPER.readValue(json, new TypeReference<List<Map<String, Object>>>() {
            });
        } catch (Exception e) {
            log.warn("统计数据解析失败: {}", e.getMessage());
            return null;
        }
    }

    /**
     * 解析模型传入的属性统计 JSON 对象字符串，格式非法时返回 null
     */
    private Map<String, Long> parseAttrCount(String json) {
        if (json == null || json.isBlank()) {
            return null;
        }
        try {
            return OBJECT_MAPPER.readValue(json, new TypeReference<Map<String, Long>>() {
            });
        } catch (Exception e) {
            log.warn("属性统计数据解析失败: {}", e.getMessage());
            return null;
        }
    }
}
