package cn.shu.wechat.service.impl;

import cn.shu.wechat.api.ContactsTools;
import cn.shu.wechat.api.MessageTools;
import cn.shu.wechat.configuration.WechatConfiguration;
import cn.shu.wechat.constant.DownloadType;
import cn.shu.wechat.constant.TulLingResultType;
import cn.shu.wechat.constant.WxReqParamsConstant;
import cn.shu.wechat.constant.WxRespConstant;
import cn.shu.wechat.core.Core;
import cn.shu.wechat.dto.response.sync.AddMsgList;
import cn.shu.wechat.dto.response.tuling.Results;
import cn.shu.wechat.dto.response.tuling.TuLingResponseBean;
import cn.shu.wechat.entity.Contacts;
import cn.shu.wechat.entity.Message;
import cn.shu.wechat.entity.Status;
import cn.shu.wechat.entity.StatusExample;
import cn.shu.wechat.mapper.MessageMapper;
import cn.shu.wechat.mapper.StatusMapper;
import cn.shu.wechat.service.IMsgHandlerFace;
import cn.shu.wechat.service.LoginService;
import cn.shu.wechat.swing.panels.chat.ChatPanelContainer;
import cn.shu.wechat.task.DownloadManager;
import cn.shu.wechat.task.DownloadTask;
import cn.shu.wechat.utils.*;
import com.alibaba.fastjson.JSON;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import jakarta.annotation.PostConstruct;
import jakarta.annotation.Resource;
import lombok.extern.log4j.Log4j2;
import org.apache.commons.lang3.StringUtils;
import org.apache.commons.lang3.ThreadUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.nio.file.Paths;
import java.time.Duration;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.regex.Matcher;
import java.util.regex.Pattern;


@Log4j2
@Component
public class IMsgHandlerFaceImpl implements IMsgHandlerFace {

    @Resource
    private MessageMapper messageMapper;

    @Resource
    private StatusMapper statusMapper;

//    @Resource
//    private Ollama ollama;

    @Resource
    private Qwen qwen;


    /**
     * autoChatUserNameList 包含 发送者：自动回复
     * 不包含：autoChatWithPersonal = true ：自动回复，false ：不回复
     */
    private boolean autoChatWithPersonal = false;

    private volatile String model;

    /**
     * 自动聊天联系人列表，包括个人、群...
     */
    public final static Set<String> autoChatUserNameList = new HashSet<>();

    @Resource
    private ChartUtil chartUtil;

    private Pattern pattern = Pattern.compile("\"([^\"]*)\"");


    /**
     * 已开启防撤回的群列表（白名单，默认所有群都不防撤回）
     */
    public final static Set<String> preventUndoMsgUserName = new HashSet<>();
    /**
     * 已关闭防撤回的个人联系人列表（黑名单，默认所有个人都防撤回）
     */
    public final static Set<String> nonPreventUndoMsgUserName = new HashSet<>();
    @Autowired
    private LoginService loginService;

    @PostConstruct
    private void initSet() {
        log.info("11. 获取自动聊天列表及防撤回列表");
        List<Status> statuses = statusMapper.selectByExample(new StatusExample());
        for (Status status : statuses) {
            if (status.getAutoStatus() != null && status.getAutoStatus() == 1) {
                autoChatUserNameList.add(status.getName());
            }
            if (status.getUndoStatus() != null && status.getUndoStatus() == 1) {
                preventUndoMsgUserName.add(status.getName());
            }
            if (status.getUndoStatus() != null && status.getUndoStatus() == 2) {
                nonPreventUndoMsgUserName.add(status.getName());
            }
        }
    }

    /**
     * 消息控制命令
     *
     * @param msg 消息
     * @return 回复消息
     */
    private List<Message> controlCommandHandler(AddMsgList msg) {
        String text = msg.getPlainText().toLowerCase();
        List<Message> messages = new ArrayList<>();

        //=========================手动发送消息=====================
        String[] split = msg.getPlainText().split(":");
        if (split.length >= 2 && msg.getFromUserName().equals(Core.getUserName())) {
            try {
//                long sleep = 100;
//                try {
//                    sleep = Long.parseLong(split[2]);
//                } catch (ArrayIndexOutOfBoundsException e) {
//
//                }
//                String s = split[1];
//                int i = Integer.parseInt(s);
//                Message build = Message.builder()
//                        .content("开始发送：" + i + "个" + split[0])
//                        .toUsername(msg.getToUserName())
//                        .msgType(WxReqParamsConstant.WXSendMsgCodeEnum.TEXT.getCode())
//                        .build();
//                MessageTools.sendMsgByUserId(build);
//                for (int j = 0; j < i; j++) {
//                    Message build1 = Message.builder()
//                            .content(split[0])
//                            .msgType(WxReqParamsConstant.WXSendMsgCodeEnum.TEXT.getCode())
//                            .toUsername(msg.getToUserName())
//                            .build();
//                    MessageTools.sendMsgByUserId(build1);
//                    try {
//                        Thread.sleep(sleep);
//                    } catch (InterruptedException e) {
//                        e.printStackTrace();
//                    }
//                }
//                return messages;
                return null;

            } catch (NumberFormatException e) {
            }
        }
        //============炸弹消息===================
        if (msg.getPlainText().equals("[Bomb]") || msg.getPlainText().equals("[炸弹]")) {
            String userName = Core.getUserSelf().getUsername();
            if (!msg.getFromUserName().equals(userName)) {
                for (int i = 0; i < 1; i++) {
                    messages.add(Message.builder()
                            .content("[Bomb]")
                            .toUsername(msg.getFromUserName())
                            .msgType(WxReqParamsConstant.WXSendMsgCodeEnum.TEXT.getCode())
                            .build());
                }
                return messages;
            }
        }

        /**
         * 自己发的消息
         * 回复时则发送给接收方，而不是消息发送者
         */
        /*String objectUserName = msg.getFromUserName();*/
        String toUserName = msg.getFromUserName();
        if (msg.getFromUserName().equals(Core.getUserName())) {
            toUserName = msg.getToUserName();
        }
        String remarkNameByGroupUserName = ContactsTools.getContactDisplayNameByUserName(toUserName);
        switch (text) {
            case "help":
            case "/h":
                if (msg.isGroupMsg()) {
                    //群消息
                    messages.add(Message.builder()
                            .content("【oauto/cauto】\n\t开启/关闭群消息自动回复(@我提问)\n"
                                    + "【opundo/cpundo】\n\t开启/关闭群消息防撤回\n"
                                    + "【ggr】\n\t群成员性别比例图\n"
                                    + "【welo】\n\t开启新成员欢迎功能\n"
                                    + "【welc】\n\t关闭新成员欢迎功能\n"
                                    + "【gpr】\n\t群成员省市分布图\n"
                                    + "【op/cp】\n\t开启/关闭全局个人用户消息自动回复\n"
                                    + "【gma10】\n\t群成员活跃度TOP10\n"
                                    + "【mf10】\n\t聊天消息关键词TOP10\n"
                                    + "【mft10】\n\t聊天消息类型TOP10\n"
                                    + "【attr_rate:{属性名}】\n\t群成员属性比例\n"
                                    + "【{消息}&amp;{时间(秒)}】\n\t延迟撤回\n"
                            )
                            .toUsername(toUserName)
                            .msgType(WxReqParamsConstant.WXSendMsgCodeEnum.TEXT.getCode())
                            .build());

                } else {
                    //个人消息
                    messages.add(Message.builder()
                            .content("【oauto/cauto】\n\t开启/关闭当前联系人自动回复\n"
                                    + "【opundo/cpundo】\n\t开启/关闭当前联系人消息防撤回\n"
                                    + "【op/cp】\n\t开启/关闭全局个人用户消息自动回复\n"
                                    + "【welo】\n\t开启新成员欢迎功能\n"
                                    + "【welc】\n\t关闭新成员欢迎功能\n"
                                    + "【mf10】\n\t聊天消息关键词TOP10\n"
                                    + "【gma10】\n\t活跃度TOP\n"
                                    + "【updateinfo】\n\t好友属性更新次数排行\n"
                                    + "【mft10】\n\t聊天消息类型TOP10\n"
                                    + "【{消息}&amp;{时间(秒)}】\n\t延迟撤回\n"
                            )
                            .toUsername(toUserName)
                            .msgType(WxReqParamsConstant.WXSendMsgCodeEnum.TEXT.getCode())
                            .build());
                }
                break;
            case "op":
                autoChatWithPersonal = true;
                messages.add(Message.builder().msgType(WxReqParamsConstant.WXSendMsgCodeEnum.TEXT.getCode())
                        .content("已开启全局个人用户自动回复功能")
                        .toUsername(toUserName).build());
                log.info("已开启全局个人用户自动回复功能");
                break;
            case "cp":
                autoChatWithPersonal = false;
                messages.add(Message.builder().msgType(WxReqParamsConstant.WXSendMsgCodeEnum.TEXT.getCode())
                        .content("已关闭全局个人用户自动回复功能")
                        .toUsername(toUserName).build());
                log.info("已关闭全局个人用户自动回复功能");
                break;
            case "oauto":
                String to = ContactsTools.getContactDisplayNameByUserName(toUserName);
                autoChatUserNameList.add(to);
                Status build = Status.builder().name(to)
                        .autoStatus((short) 1).build();
                statusMapper.insertOrUpdateSelectiveForSqlite(build);
                if(ChatPanelContainer.getContext().isCurrentRoom(toUserName)) {
                    ChatPanelContainer.get(toUserName).getChatMessagePanel().getChatMessageEditorPanel().setUndoAndAutoLabel();
                }

                messages.add(Message.builder().msgType(WxReqParamsConstant.WXSendMsgCodeEnum.TEXT.getCode())
                        .content("已开启【" + remarkNameByGroupUserName + "】自动回复功能")
                        .toUsername(toUserName).build());
                log.info("已开启【" + remarkNameByGroupUserName + "】自动回复功能");
                break;
            case "cauto":
                to = ContactsTools.getContactDisplayNameByUserName(toUserName);
                autoChatUserNameList.remove(to);
               build = Status.builder().name(to)
                        .autoStatus((short) 2).build();
                statusMapper.insertOrUpdateSelectiveForSqlite(build);
                if(ChatPanelContainer.getContext().isCurrentRoom(toUserName)) {
                    ChatPanelContainer.get(toUserName).getChatMessagePanel().getChatMessageEditorPanel().setUndoAndAutoLabel();
                }
                messages.add(Message.builder().msgType(WxReqParamsConstant.WXSendMsgCodeEnum.TEXT.getCode())
                        .content("已关闭【" + remarkNameByGroupUserName + "】自动回复功能")
                        .toUsername(toUserName).build());
                log.info("已关闭【" + remarkNameByGroupUserName + "】自动回复功能");
                break;
            case "welo":
                to = ContactsTools.getContactDisplayNameByUserName(toUserName);
                 build = Status.builder().name(to)
                         .key("welcome")
                         .value("true").build();
                statusMapper.insertOrUpdateSelectiveForSqlite(build);

                messages.add(Message.builder().msgType(WxReqParamsConstant.WXSendMsgCodeEnum.TEXT.getCode())
                        .content("已开启【" + remarkNameByGroupUserName + "】新成员欢迎功能")
                        .toUsername(toUserName).build());
                log.info("已开启【" + remarkNameByGroupUserName + "】新成员欢迎功能");
                break;
            case "welc":
                to = ContactsTools.getContactDisplayNameByUserName(toUserName);
                build = Status.builder().name(to)
                        .key("welcome")
                        .value("false").build();
                statusMapper.insertOrUpdateSelectiveForSqlite(build);

                messages.add(Message.builder().msgType(WxReqParamsConstant.WXSendMsgCodeEnum.TEXT.getCode())
                        .content("已关闭【" + remarkNameByGroupUserName + "】新成员欢迎功能")
                        .toUsername(toUserName).build());
                log.info("已关闭【" + remarkNameByGroupUserName + "】新成员欢迎功能");
                break;
            case "opundo":
                to = ContactsTools.getContactDisplayNameByUserName(toUserName);
                if (msg.isGroupMsg()) {
                    preventUndoMsgUserName.add(to);
                } else {
                    nonPreventUndoMsgUserName.remove(to);
                }
                build = Status.builder().name(to)
                        .undoStatus((short) 1).build();
                statusMapper.insertOrUpdateSelectiveForSqlite(build);
                if(ChatPanelContainer.getContext().isCurrentRoom(toUserName)) {
                    ChatPanelContainer.get(toUserName).getChatMessagePanel().getChatMessageEditorPanel().setUndoAndAutoLabel();
                }

                messages.add(Message.builder().msgType(WxReqParamsConstant.WXSendMsgCodeEnum.TEXT.getCode())
                        .content("已开启【" + remarkNameByGroupUserName + "】防撤回功能")
                        .toUsername(toUserName).build());
                log.info("已开启【" + remarkNameByGroupUserName + "】防撤回功能");
                break;
            case "cpundo":
                to = ContactsTools.getContactDisplayNameByUserName(toUserName);
                build = Status.builder().name(to)
                        .undoStatus((short) 2).build();
                statusMapper.insertOrUpdateSelectiveForSqlite(build);
                if (msg.isGroupMsg()) {
                    preventUndoMsgUserName.remove(to);
                } else {
                    nonPreventUndoMsgUserName.add(to);
                }
                if(ChatPanelContainer.getContext().isCurrentRoom(toUserName)) {
                    ChatPanelContainer.get(toUserName).getChatMessagePanel().getChatMessageEditorPanel().setUndoAndAutoLabel();

                }

                messages.add(Message.builder().msgType(WxReqParamsConstant.WXSendMsgCodeEnum.TEXT.getCode())
                        .content("已关闭【" + remarkNameByGroupUserName + "】防撤回功能")
                        .toUsername(toUserName).build());
                log.info("已关闭【" + remarkNameByGroupUserName + "】防撤回功能");
                break;
            case "ggr":
                if (msg.isGroupMsg()) {
                    Optional<String> pathOptional = chartUtil.makeContactsAttrPieChartAsPng(toUserName, "sex", 960, 540);
                    if (pathOptional.isPresent()) {
                        //群消息
                        messages.add(MessageTools.toPicMessage(pathOptional.get(), toUserName));
                    }
                    log.info("计算群【" + remarkNameByGroupUserName + "】成员性别分布图");
                }

                break;
            case "gpr":
                if (msg.isGroupMsg()) {
                    Optional<String> pathOptional = chartUtil.makeContactsAttrPieChartAsPng(toUserName, "province", 1920, 1080);
                    if (pathOptional.isPresent()) {
                        //群消息
                        messages.add(MessageTools.toPicMessage(pathOptional.get(), toUserName));
                    }

                    log.info("计算群【" + remarkNameByGroupUserName + "】成员省份分布图");
                }
                break;
            case "gmt10":
                break;
            case "pmt10":
                break;
            case "gma10":
                //群成员活跃度排名
                if (msg.isGroupMsg()) {
                    String imgPath = chartUtil.makeWXMemberOfGroupActivityFile(toUserName);
                    messages.add(MessageTools.toPicMessage(imgPath, toUserName));
                    log.info("计算【" + remarkNameByGroupUserName + "】成员活跃度");
                }else{
                    String imgPath = chartUtil.makeWXUserActivityFile(toUserName);
                    messages.add(MessageTools.toPicMessage(imgPath, toUserName));
                    log.info("计算聊天双方消息数");
                }
                break;
            case "mf10": {
                //聊天词语频率排名
                String imgPath = chartUtil.makeWXGroupMessageTopFile(toUserName);
                messages.add(MessageTools.toPicMessage(imgPath, toUserName));
                log.info("计算【" + remarkNameByGroupUserName + "】聊天关键词");
                break;
            }
            case "mft10": {
                //聊天词语频率排名
                String imgPath = chartUtil.makeWXGroupMessageTypeTopFile(toUserName);
                messages.add(MessageTools.toPicMessage(imgPath, toUserName));
                log.info("计算【" + remarkNameByGroupUserName + "】聊天类型");
                break;
            }
            case "updateinfo":{
                //生成自己的聊天类型
                List<String> imgs = chartUtil.makeWXContactUpdateAttrBarChart();
                for (String s : imgs) {
                    //群消息
                    messages.add(MessageTools.toPicMessage(s, toUserName));
                }

                log.info("计算【" + Core.getUserName() + "】所有好友聊天类型及关键词");
                break;
            }
            case "不要问了":
            case "不要问我":
                if (msg.getFromUserName().equals(Core.getUserName())) {
                    messages.add(Message.builder().msgType(WxReqParamsConstant.WXSendMsgCodeEnum.VOICE.getCode())
                            .filePath("D:/weixin/MSGTYPE_VOICE/dont_ask.mp3")
                            .toUsername(toUserName).build());
                }
                break;
            default:
                break;


        }
        //延迟撤回消息，text:1  延迟一秒
        if (msg.getFromUserName().equals(Core.getUserName())) {
            try {
                String replace = msg.getPlainText();
                int i = replace.indexOf("&amp;");
                if (i != -1) {
                    long sleep = Long.parseLong(replace.substring(i + 5));
                    final long relay = sleep == 0 ? 2 * 60 * 1000 : sleep * 1000;
                    ExecutorServiceUtil.getGlobalExecutorService().execute(() -> {
                        SleepUtils.sleep(relay);
                        try {
                            MessageTools.sendRevokeMsgByUserId(msg.getToUserName(), msg.getMsgId(), msg.getNewMsgId() + "");
                        } catch (IOException | InterruptedException e) {
                            log.error(e.getMessage());
                        }
                    });
                }
            } catch (Exception e) {

            }

        }
        if (text.startsWith("attr_rate") && msg.isGroupMsg()) {
            String substring = msg.getPlainText().substring(msg.getPlainText().indexOf(":") + 1);
            Optional<String> pathOptional = chartUtil.makeContactsAttrPieChartAsPng(toUserName, substring, 1920, 1080);
            if (pathOptional.isPresent()) {
                //群消息
                messages.add(MessageTools.toPicMessage(pathOptional.get(), toUserName));
            }
            log.info("计算群【" + remarkNameByGroupUserName + "】成员" + substring + "比例");
        }
        return messages;
    }

    @Override
    public List<Message> textMsgHandle(AddMsgList msg) {

        String text = msg.getPlainText();

        //处理控制命令
        List<Message> messages = controlCommandHandler(msg);
        if (!messages.isEmpty()) {
            return messages;
        }

        try {
            //是否需要自动回复
            String to = ContactsTools.getContactDisplayNameByUserName(msg.getFromUserName());
            if ((text.startsWith("@机器人:")||text.startsWith("@机器人：")) && to.equals(Core.getNickName())) {
                messages = autoReply(text.replaceFirst("@机器人:","").replaceFirst("@机器人：",""), msg);
            }
            if (autoChatUserNameList.contains(to)) {
                if (msg.isGroupMsg()){
                    String atOnlyMe = ChatUtil.isAtOnlyMe(msg.getFromUserName(), text);
                    if (StringUtils.isNotBlank(atOnlyMe)) {
                        messages = autoReply(text.replace(atOnlyMe,""), msg);
                        for (Message message : messages) {
                            message.setContent("@"+ContactsTools.getMemberDisplayNameOfGroup(msg.getFromUserName(),msg.getMemberName())+" "+message.getContent());
                        }
                    }
                }else{
                    messages = autoReply(text, msg);
                }

            } else if (autoChatWithPersonal && !msg.isGroupMsg()) {
                messages = autoReply(text, msg);
            } else if (text.startsWith("；") && msg.getFromUserName().equals(Core.getUserName())) {
                messages = autoReply(text.substring(1), msg);
                for (Message message : messages) {
                    message.setToUsername(msg.getToUserName());
                }
            }
        } catch (NullPointerException e) {
            log.error(e.getMessage());
        }
        return messages;
    }

    /**
     * 自动回复
     *
     * @param text
     * @param msg
     * @return
     * @throws IOException
     */
    private List<Message> autoReply(String text, AddMsgList msg)  {
        try {
            if (StringUtils.isBlank(model)) {
                synchronized (this) {
                    if (StringUtils.isBlank(model)) {
                        Status all = statusMapper.selectOne(Wrappers.<Status>lambdaQuery().eq(Status::getName, "all"));
                        if(all !=null && all.getKey().equals("model") && StringUtils.isNotEmpty(all.getValue())){
                            model = all.getValue();
                        }
                    }

                }
            }
            if (StringUtils.isNotEmpty(model)) {
                String result = qwen.chat(msg.getMemberName() == null ? msg.getFromUserName() : msg.getMemberName(),
                        msg.getFromUserName().equals(Core.getUserName())?msg.getToUserName():msg.getFromUserName()
                        , text,model);
                List<Message> messageList = Collections.singletonList(Message.builder()
                        .msgType(WxReqParamsConstant.WXSendMsgCodeEnum.TEXT.getCode())
                        .toUsername(msg.getFromUserName().equals(Core.getUserName())?msg.getToUserName():msg.getFromUserName())
                        .content(result).build());
                return messageList;
            }else{
                log.error("未配置模型！");
            }

        } catch (Exception e) {
            log.error(e.getMessage());
        }
        return Collections.emptyList();
    }

    /**
     * 图片消息(non-Javadoc)
     *
     * @see
     */
    @Override
    public List<Message> picMsgHandle(AddMsgList msg) {
        try {
            //是否需要自动回复
            String to = ContactsTools.getContactDisplayNameByUserName(msg.getFromUserName());
            String msgFilePath = msg.getFilePath();
            if (autoChatUserNameList.contains(to)) {
                DownloadManager.awaitDownloadTimeOut(msgFilePath);
//                String result = qwen.chatWithPic(msg.getFromUserName(), Paths.get(msgFilePath));
//                return Collections.singletonList(Message.builder()
//                        .msgType(WxReqParamsConstant.WXSendMsgCodeEnum.TEXT.getCode())
//                        .toUsername(msg.getFromUserName())
//                        .content(result).build());
            } else if (autoChatWithPersonal && !msg.isGroupMsg()) {
                DownloadManager.awaitDownloadTimeOut(msgFilePath);
//                String result = qwen.chatWithPic(msg.getFromUserName(),Paths.get(msgFilePath));
//                return Collections.singletonList(Message.builder()
//                        .msgType(WxReqParamsConstant.WXSendMsgCodeEnum.TEXT.getCode())
//                        .toUsername(msg.getFromUserName())
//                        .content(result).build());
            }
        } catch (NullPointerException e) {
            log.error(e.getMessage(),e);
        }
        return null;
    }

    /**
     * 语音消息(non-Javadoc)
     *
     * @see
     */
    @Override
    public List<Message> voiceMsgHandle(AddMsgList msg) {

        return null;
    }


    @Override
    public List<Message> videoMsgHandle(AddMsgList msg) {

        return null;
    }

    @Override
    public List<Message> undoMsgHandle(AddMsgList msg) {
        String to = ContactsTools.getContactDisplayNameByUserName(msg.getFromUserName());
        //群：白名单模式，默认不防撤回；个人：黑名单模式，默认防撤回
        if (msg.isGroupMsg()) {
            if (!preventUndoMsgUserName.contains(to)) {
                return null;
            }
        } else {
            if (nonPreventUndoMsgUserName.contains(to)) {
                return null;
            }
        }
        /*============获取被撤回的消息id============*/
        Map<String, Object> map = msg.getContentMap();
        Object msgId = map.get("sysmsg.revokemsg.msgid");
        if (msgId == null) {
            log.error("撤回消息id is null。");
            return null;
        }

        //查询历史消息
        List<Message> messages = messageMapper.selectList(Wrappers.<Message>lambdaQuery()
                .eq(Message::getMsgId, msgId.toString()));
        if (messages.isEmpty()) {
            log.error("未获取到历史消息。");
            return null;
        }
        Message oldMessage = messages.get(0);
        //设置撤回状态
        String roomId = msg.getFromUserName();
        if (roomId.equals(Core.getUserName())) {
            roomId = msg.getToUserName();
        }
        //在被撤回的消息旁边标注“已撤回”
        if (ChatPanelContainer.getContext().isCurrentRoom(roomId)) {
            ChatPanelContainer.get(roomId).getChatMessagePanel().setRevokeStatus(oldMessage.getId());
        }



        //==============是否为自己的消息
        String oldMsgFromUserName = oldMessage.getFromUsername();
        //自己的撤回消息不处理
        if (Core.getUserName().equals(oldMsgFromUserName)) {
            return null;
        }
        ArrayList<Message> results = new ArrayList<>();
        Message message = null;
        //撤回消息的用户的昵称
        String fromNickName = "";
        if (msg.isGroupMsg()) {
            fromNickName = ContactsTools.getMemberDisplayNameOfGroup(msg.getFromUserName(), msg.getMemberName());
        } else {
            fromNickName = ContactsTools.getContactNickNameByUserName(msg.getFromUserName());
        }

        String realMsgContent = oldMessage.getContent();
        String filePath = oldMessage.getFilePath();

        String createTime = oldMessage.getCreateTime().format(DateTimeFormatter.ofPattern(DateUtils.YYYY_MM_DD_HH_MM_SS)).substring(10);
        switch (WxRespConstant.WXReceiveMsgCodeEnum.getByCode(oldMessage.getMsgType())) {
            case MSGTYPE_TEXT: {
                message = Message.builder()
                        .content("【" + fromNickName + " " + createTime + " " + "】撤回的消息：" + realMsgContent)
                        .msgType(WxRespConstant.WXReceiveMsgCodeEnum.MSGTYPE_TEXT.getCode())
                        .toUsername(msg.getFromUserName())
                        .build();
                results.add(message);
                break;
            }
            case MSGTYPE_IMAGE: {
                message = Message.builder()
                        .content("【" + fromNickName + " " + createTime + " " + "】撤回的图片：")
                        .msgType(WxRespConstant.WXReceiveMsgCodeEnum.MSGTYPE_TEXT.getCode())
                        .toUsername(msg.getFromUserName())
                        .build();
                results.add(message);
                oldMessage.setId(UUID.randomUUID().toString().replace("-", ""));
                oldMessage.setFromUsername(Core.getUserName());
                oldMessage.setToUsername(msg.getFromUserName());
                results.add(oldMessage);
                break;
            }
            case MSGTYPE_EMOTICON:
                message = Message.builder()
                        .content("【" + fromNickName + " " + createTime + " " + "】撤回的表情：")
                        .msgType(WxRespConstant.WXReceiveMsgCodeEnum.MSGTYPE_TEXT.getCode())
                        .toUsername(msg.getFromUserName())
                        .build();
                results.add(message);
                oldMessage.setId(UUID.randomUUID().toString().replace("-", ""));
                oldMessage.setFromUsername(Core.getUserName());
                oldMessage.setToUsername(msg.getFromUserName());
                results.add(oldMessage);
                break;
            case MSGTYPE_VOICE:
                message = Message.builder()
                        .content("【" + fromNickName + " " + createTime + " " + "】撤回的语音：")
                        .msgType(WxRespConstant.WXReceiveMsgCodeEnum.MSGTYPE_TEXT.getCode())
                        .toUsername(msg.getFromUserName())
                        .build();
                results.add(message);
                oldMessage.setId(UUID.randomUUID().toString().replace("-", ""));
                oldMessage.setFromUsername(Core.getUserName());
                oldMessage.setContent("");
                oldMessage.setToUsername(msg.getFromUserName());
                results.add(oldMessage);
                break;
            case MSGTYPE_VIDEO:
                message = Message.builder()
                        .content("【" + fromNickName + " " + createTime + " " + "】撤回的视频：")
                        .msgType(WxRespConstant.WXReceiveMsgCodeEnum.MSGTYPE_TEXT.getCode())
                        .toUsername(msg.getFromUserName())
                        .build();
                results.add(message);
                oldMessage.setId(UUID.randomUUID().toString().replace("-", ""));
                oldMessage.setFromUsername(Core.getUserName());
                oldMessage.setToUsername(msg.getFromUserName());
                results.add(oldMessage);
                break;
            case MSGTYPE_MAP: {
                //TODO 地图消息可直接发送
                String msgJson = oldMessage.getMsgJson();
                AddMsgList addMsgList = JSON.parseObject(msgJson, AddMsgList.class);
                String oriContent = addMsgList.getOriContent();
                Map<String, Object> stringObjectMap = XmlStreamUtil.toMap(oriContent);
                Object label = stringObjectMap.get("msg.location.attr.label");
                Object poiname = stringObjectMap.get("msg.location.attr.poiname");
                message = Message.builder()
                        .content("【" + fromNickName + " " + createTime + " " + "】撤回的定位：" + label + "(" + poiname + ")")
                        .msgType(WxRespConstant.WXReceiveMsgCodeEnum.MSGTYPE_TEXT.getCode())
                        .toUsername(msg.getFromUserName())
                        .build();
                results.add(message);
                message = Message.builder()
                        .content(oldMessage.getOriContent())
                        .toUsername(msg.getFromUserName())
                        .msgType(WxRespConstant.WXReceiveMsgCodeEnum.MSGTYPE_MAP.getCode())
                        .build();
                results.add(message);
                break;
            }
            case MSGTYPE_SHARECARD: {
                message = Message.builder()
                        .content("【" + fromNickName + " " + createTime + " " + "】撤回的联系人名片：")
                        .msgType(WxRespConstant.WXReceiveMsgCodeEnum.MSGTYPE_TEXT.getCode())
                        .toUsername(msg.getFromUserName())
                        .build();
                results.add(message);
                message = Message.builder()
                        .content(oldMessage.getContent())
                        .msgType(WxRespConstant.WXReceiveMsgCodeEnum.MSGTYPE_SHARECARD.getCode())
                        .toUsername(msg.getFromUserName())
                        .build();

                MessageTools.setMessageCardField(oldMessage.getContent(), message);
                results.add(message);
                break;
            }
            case MSGTYPE_APP: {
                Map<String, Object> oldMsgContentMap = new HashMap<>();
                try {
                    oldMsgContentMap = XmlStreamUtil.toMap(XmlStreamUtil.formatXml(realMsgContent));
                } catch (Exception e) {
                    e.printStackTrace();
                }
                msg.setContentMap(map);
                Object desc = oldMsgContentMap.get("msg.appmsg.des");
                Object url = oldMsgContentMap.get("msg.appmsg.url");
                Object title = oldMsgContentMap.get("msg.appmsg.title");
                Object thumbUrl = oldMsgContentMap.get("msg.appmsg.thumburl");
                Object sourceIconUrl = oldMsgContentMap.get("msg.appmsg.weappinfo.weappiconurl");
                Object sourceName = oldMsgContentMap.get("msg.appmsg.sourcedisplayname");
                Object height = oldMsgContentMap.get("msg.appmsg.appattach.cdnthumbheight");
                Object width = oldMsgContentMap.get("msg.appmsg.appattach.cdnthumbwidth");
                switch (WxRespConstant.WXReceiveMsgCodeOfAppEnum.getByCode(oldMessage.getAppMsgType())) {
                    case OTHER:
                        break;
                    case LINK:
                        message = Message.builder()
                                .content("【" + fromNickName + " " + createTime + " " + "】撤回的收藏消息："
                                        + title + "," + url)
                                .msgType(WxRespConstant.WXReceiveMsgCodeEnum.MSGTYPE_TEXT.getCode())
                                .toUsername(msg.getFromUserName())
                                .build();
                        results.add(message);
                        break;

                    case PROGRAM:
                        message = Message.builder()
                                .content("【" + fromNickName + " " + createTime + " " + "】撤回的小程序：" + realMsgContent)
                                .msgType(WxRespConstant.WXReceiveMsgCodeEnum.MSGTYPE_TEXT.getCode())
                                .toUsername(msg.getFromUserName())
                                .build();
                        results.add(message);
                        break;
                    case MUSIC:
                        message = Message.builder()
                                .content("【" + fromNickName + " " + createTime + " " + "】撤回的音乐：")
                                .msgType(WxRespConstant.WXReceiveMsgCodeEnum.MSGTYPE_TEXT.getCode())
                                .toUsername(msg.getFromUserName())
                                .build();
                        results.add(message);
                        message = oldMessage;
                        message.setId(UUID.randomUUID().toString().replace("-", ""));
                        message.setFromUsername(Core.getUserName());
                        message.setToUsername(msg.getFromUserName());
                        results.add(message);
                        break;
                    case FILE:
                    default: {
                        //目前是文件消息
                        message = Message.builder()
                                .content("【" + fromNickName + " " + createTime + " " + "】撤回的APP消息：")
                                .msgType(WxRespConstant.WXReceiveMsgCodeEnum.MSGTYPE_TEXT.getCode())
                                .toUsername(msg.getFromUserName())
                                .build();
                        results.add(message);
                        message = oldMessage;
                        message.setId(UUID.randomUUID().toString().replace("-", ""));
                        message.setFromUsername(Core.getUserName());
                        message.setToUsername(msg.getFromUserName());
                        results.add(message);
                        break;
                    }
                }
                if (message != null) {
                    message.setTitle(title == null ? null : title.toString());
                    message.setDesc(desc == null ? null : desc.toString());
                    message.setImgWidth(width == null ? null : Integer.parseInt(width.toString()));
                    message.setImgHeight(height == null ? null : Integer.parseInt(height.toString()));
                    message.setThumbUrl(thumbUrl == null ? null : thumbUrl.toString());
                    message.setUrl(url == null ? null : url.toString());
                    message.setSourceIconUrl(sourceIconUrl == null ? null : sourceIconUrl.toString());
                    message.setSourceName(sourceName == null ? null : sourceName.toString());
                }
                break;
            }
                default:
                    break;

        }
        return results;
    }

    @Override
    public List<Message> addFriendMsgHandle(AddMsgList msg) {
        log.info(LogUtil.printFromMeg(msg, WxRespConstant.WXReceiveMsgCodeEnum.MSGTYPE_VERIFYMSG.getCode()));
        //自动同意
  /*      MessageTools.addFriend(msg, true);
        String content = msg.getContent();
        Map<String, Object> stringObjectMap = XmlStreamUtil.toMap(content);
        Object o = stringObjectMap.get("msg.attr.content");
        if (o == null || StringUtils.isEmpty(o.toString())) {
            content = "添加你为好友";
        } else {
            content = o.toString();
        }
        AddMsgList addMsgList = new AddMsgList();
        addMsgList.setFromUserName(msg.getRecommendInfo().getUserName());

        addMsgList.setToUserName(Core.getUserName());
        addMsgList.setContent(content);
        addMsgList.setMsgType(WXReceiveMsgCodeEnum.MSGTYPE_SYS.getCode());
        msgCenter.handleNewMsg(addMsgList);*/

        return null;
    }

    @Override
    public List<Message> systemMsgHandle(AddMsgList msg) {

        //判断是否加入群里消息
        if (msg.getContent().contains("加入了群聊")|| msg.getContent().contains("加入群聊")){
            // 正则匹配双引号中的内容
            Status welcome = statusMapper.selectOne(Wrappers.<Status>lambdaQuery().eq(Status::getKey, "welcome").eq(Status::getName,ContactsTools.getContactDisplayNameByUserName(msg.getFromUserName())));
            if (welcome == null || "false".equals(welcome.getValue())) {
                return null;
            }
            Matcher matcher = pattern.matcher(msg.getPlainText());
            if (msg.getContent().contains("加入了群聊") && !msg.getContent().startsWith("你")){
                matcher.find();
            }
            List<Message> results = new ArrayList<>();
            if (matcher.find()) {
                String nickName = EmojiUtil.emojiFormatter(matcher.group(1));
                Optional<Contacts> groupMemberByNickName = ContactsTools.findGroupMemberByNickName(Core.getMemberMap().get(msg.getFromUserName()).getMemberlist(), nickName);
                if (groupMemberByNickName.isEmpty() || groupMemberByNickName.get().getSex() == null) {
                    ThreadUtils.sleepQuietly(Duration.ofSeconds(10));
                    DownloadTask<Void> task = new DownloadTask<>();
                    task.setTaskId("WebWxBatchGetContact");
                    task.setGroupName(msg.getFromUserName());
                    task.setType(DownloadType.GetBatchContacts);
                    DownloadManager.submitNewAwait(task);
                }
                groupMemberByNickName = ContactsTools.findGroupMemberByNickName(Core.getMemberMap().get(msg.getFromUserName()).getMemberlist(), nickName);
                if (groupMemberByNickName.isPresent()) {
                    Contacts contacts = groupMemberByNickName.get();
                    StringBuilder content = new StringBuilder("欢迎【" + nickName + "】加入群聊");
                    if (contacts.getSex() != null) {
                        content.append("\n性别：").append(contacts.getSex() == 1 ? "男" : "女");
                    }
                    if (contacts.getProvince() != null || contacts.getCity() != null) {
                        content.append("\n城市：")
                                .append(contacts.getProvince() == null ? "" : contacts.getProvince())
                                .append(contacts.getCity() == null ? "" : contacts.getCity());
                    }
                    if (contacts.getSignature() != null) {
                        content.append("\n签名：").append(EmojiUtil.emojiFormatter(contacts.getSignature()));
                    }
                    results.add(Message.builder()
                            .content(content.toString())
                            .msgType(WxRespConstant.WXReceiveMsgCodeEnum.MSGTYPE_TEXT.getCode())
                            .toUsername(msg.getFromUserName())
                            .build());
                }else{
                    results.add(Message.builder()
                            .content("欢迎【"+nickName+"】加入群聊")
                            .msgType(WxRespConstant.WXReceiveMsgCodeEnum.MSGTYPE_TEXT.getCode())
                            .toUsername(msg.getFromUserName())
                            .build());
                }

                return results;
            }
        }
        return null;
    }

    @Override
    public List<Message> emotionMsgHandle(AddMsgList msg) {
        try {
            //是否需要自动回复
            String to = ContactsTools.getContactDisplayNameByUserName(msg.getFromUserName());
            String msgFilePath = msg.getFilePath();
            if (autoChatUserNameList.contains(to)) {
//                DownloadManager.awaitDownloadTimeOut(msgFilePath);
//                String result = qwen.chatWithPic(msg.getFromUserName(), Paths.get(msgFilePath));
//
//                return Collections.singletonList(Message.builder()
//                        .msgType(WxReqParamsConstant.WXSendMsgCodeEnum.TEXT.getCode())
//                        .toUsername(msg.getFromUserName())
//                        .content(result).build());
            } else if (autoChatWithPersonal && !msg.isGroupMsg()) {
               // DownloadManager.awaitDownloadTimeOut(msgFilePath);
//                String result = qwen.chatWithPic(msg.getFromUserName(),Paths.get(msgFilePath));
//                return Collections.singletonList(Message.builder()
//                        .msgType(WxReqParamsConstant.WXSendMsgCodeEnum.TEXT.getCode())
//                        .toUsername(msg.getFromUserName())
//                        .content(result).build());
            }
        } catch (NullPointerException e) {
            log.error(e.getMessage());
        }
        return null;
    }

    @Override
    public List<Message> appMsgHandle(AddMsgList msg) {
        switch (WxRespConstant.WXReceiveMsgCodeOfAppEnum.getByCode(msg.getAppMsgType())) {
            case OTHER:
                break;
            case LINK:
                break;
            case FILE:
                break;
            case PROGRAM:
                break;
        }
        return null;
    }

    @Override
    public List<Message> verifyAddFriendMsgHandle(AddMsgList msg) {
        return null;
    }

    @Override
    public List<Message> mapMsgHandle(AddMsgList msg) {
        return null;
    }


    @Override
    public List<Message> nameCardMsgHandle(AddMsgList msg) {

        return null;
    }

    /**
     * 处理图灵消息
     *
     * @param tl
     * @return
     */
    private List<Message> handleTuLingMsg(TuLingResponseBean tl, AddMsgList msg) {
        ArrayList<Message> msgMessages = new ArrayList<>();
        List<Results> results = tl.getResults();
        for (Results result : results) {
            String msgStr = result.getValues().getText();
            if (msg.isGroupMsg() && msg.getMentionMeUserNickName() != null) {
                msgStr = "@" + msg.getMentionMeUserNickName() + " " + msgStr;
            }
            Message.MessageBuilder msgBuilder = Message.builder()
                    .toUsername(msg.getFromUserName())
                    .content(msgStr);
            switch (TulLingResultType.getByCode(result.getResultType())) {
                case URL:
                case NEWS:
                case TEXT:
                    msgBuilder.msgType(WxReqParamsConstant.WXSendMsgCodeEnum.TEXT.getCode());
                    msgBuilder.content(WechatConfiguration.getInstance().getAutoChatPrefix()
                            +msgStr + WechatConfiguration.getInstance().getAutoChatSuffix());
                    break;
                case IMAGE:
                    msgBuilder.msgType(WxReqParamsConstant.WXSendMsgCodeEnum.PIC.getCode());
                    break;
                case VIDEO:
                    msgBuilder.msgType(WxReqParamsConstant.WXSendMsgCodeEnum.VIDEO.getCode());
                    break;
                case VOICE:
                    msgBuilder.msgType(WxReqParamsConstant.WXSendMsgCodeEnum.VOICE.getCode());
                    break;
                case DEFAULT:
            }
            msgMessages.add(msgBuilder.build());
        }
        return msgMessages;
    }

}
