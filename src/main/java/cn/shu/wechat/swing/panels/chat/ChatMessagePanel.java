package cn.shu.wechat.swing.panels.chat;

import cn.shu.wechat.api.ContactsTools;
import cn.shu.wechat.api.MessageTools;
import cn.shu.wechat.configuration.WechatConfiguration;
import cn.shu.wechat.constant.DownloadType;
import cn.shu.wechat.constant.WxRespConstant;
import cn.shu.wechat.core.Core;
import cn.shu.wechat.dto.response.msg.send.WebWXSendMsgResponse;
import cn.shu.wechat.entity.Contacts;
import cn.shu.wechat.entity.Message;
import cn.shu.wechat.entity.SelectUserData;
import cn.shu.wechat.entity.subtype.ImageMessage;
import cn.shu.wechat.entity.subtype.TextMessage;
import cn.shu.wechat.entity.subtype.VideoMessage;
import cn.shu.wechat.entity.subtype.app.AppMessage;
import cn.shu.wechat.entity.subtype.app.FileOfAppMessage;
import cn.shu.wechat.swing.adapter.message.BaseMessageViewHolder;
import cn.shu.wechat.swing.adapter.message.MessageAdapter;
import cn.shu.wechat.swing.adapter.message.app.attachment.MessageRightAttachmentViewHolder;
import cn.shu.wechat.swing.adapter.message.image.MessageRightImageViewHolder;
import cn.shu.wechat.swing.adapter.message.video.MessageRightVideoViewHolder;
import cn.shu.wechat.swing.adapter.message.video.MessageVideoViewHolder;
import cn.shu.wechat.swing.components.Colors;
import cn.shu.wechat.swing.components.FileChooserUtil;
import cn.shu.wechat.swing.components.GBC;
import cn.shu.wechat.swing.components.RCBorder;
import cn.shu.wechat.swing.components.message.FileEditorThumbnail;
import cn.shu.wechat.swing.frames.MainFrame;
import cn.shu.wechat.swing.frames.RemindUserDialog;
import cn.shu.wechat.swing.panels.ParentAvailablePanel;
import cn.shu.wechat.swing.panels.left.tabcontent.RoomsPanel;
import cn.shu.wechat.swing.tasks.UploadTaskCallback;
import cn.shu.wechat.task.DownloadManager;
import cn.shu.wechat.task.DownloadTask;
import cn.shu.wechat.utils.*;
import lombok.Getter;
import lombok.extern.log4j.Log4j2;
import org.apache.commons.lang3.StringUtils;

import javax.swing.*;
import javax.swing.text.BadLocationException;
import javax.swing.text.Document;
import javax.swing.text.Element;
import javax.swing.text.StyleConstants;
import java.awt.*;
import java.awt.event.KeyAdapter;
import java.awt.event.KeyEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.io.File;
import java.time.LocalDateTime;
import java.util.*;
import java.util.List;
import java.util.Queue;

/**
 * 右侧聊天面板
 * <p>
 * Created by 舒新胜 on 17-5-30.
 */
@Log4j2
public class ChatMessagePanel extends ParentAvailablePanel implements SendMsgListener {
    /**
     * 消息面板
     */
    private ChatMessageViewerPanel chatMessageViewerPanel;

    /**
     *  用户列表
     */
    private final RemindUserDialog remindUserDialog = new RemindUserDialog(MainFrame.getContext(), true);


    /**
     * 消息列表
     */
    private final List<Message> messageItems = new ArrayList<>();

    /**
     * 消息适配器
     */
    private MessageAdapter adapter;

    private static String lastOpenDir;
    /**
     * 当前房间id
     */
    private final String roomId;
    /**
     * 保留最近发消息的5个人 @列表展示
     */
    private final Map<String, String> recentSenderUser = new LinkedHashMap<>(16, 0.75f, true) {

        @Override
        protected boolean removeEldestEntry(Map.Entry<String, String> eldest) {
            return size() > 10;
        }
    };


    /**
     * 每次加载的消息条数
     */
    private final int PAGE_LENGTH = 10;
    /**
     * 消息输入框
     */
    @Getter
    private ChatMessageEditorPanel chatMessageEditorPanel;


    private final int MAX_SHARE_ATTACHMENT_UPLOAD_COUNT = 1024;

    private final Queue<String> shareAttachmentUploadQueue = new ArrayDeque<>(MAX_SHARE_ATTACHMENT_UPLOAD_COUNT);





    public ChatMessagePanel(JPanel parent, String roomId) {

        super(parent);
        this.roomId = roomId;

        initComponents();
        initView();
        setListeners();
    }




    private void initView() {
        this.setLayout(new GridBagLayout());
        add(chatMessageViewerPanel, new GBC(0, 0).setFill(GBC.BOTH).setWeight(1, 4));
        add(chatMessageEditorPanel, new GBC(0, 1).setFill(GBC.BOTH).setWeight(1, 1));

    }

    private void initComponents() {

        chatMessageViewerPanel = new ChatMessageViewerPanel(this,roomId,messageItems);


        chatMessageViewerPanel.setBorder(new RCBorder(RCBorder.BOTTOM, Colors.LIGHT_GRAY));

        adapter = new MessageAdapter(messageItems, roomId);
        adapter.setSendMsgListener(this);

        chatMessageViewerPanel.getMessageListView().setAdapter(adapter);

        chatMessageEditorPanel = new ChatMessageEditorPanel(this, roomId);

        chatMessageEditorPanel.setPreferredSize(new Dimension(MainFrame.DEFAULT_WIDTH, MainFrame.DEFAULT_WIDTH / 4));


    }


    /**
     * 解析输入框中的内容并发送消息
     */
    private void sendMessage() throws BadLocationException {
        List<Object> inputDatas = parseEditorInput();
        boolean isImageOrFile = false;
        for (Object data : inputDatas) {

            switch (data) {
                case String s->{
                    if (StringUtils.isEmpty(s)) {
                        continue;
                    }
                    if ("\n".equals(data)){
                        continue;
                    }
                    //文本消息
                    sendTextMessage(s);
                }
                case JLabel label->{
                    //图片消息
                    isImageOrFile = true;
                    ImageIcon icon = (ImageIcon) label.getIcon();
                    String path = icon.getDescription();
                    if (StringUtils.isNotEmpty(path)) {
                        shareAttachmentUploadQueue.add(path);
                    }
                    RoomsPanel.getContext().updateRoomItem(roomId, 0
                            , "[图片]发送中..."
                            , LocalDateTime.now(),ContactsTools.isMute(roomId),false);
                }
                case ImageIcon imageIcon->{
                    sendEmojiMessage(imageIcon);
                }
                case FileEditorThumbnail component->{
                    isImageOrFile = true;
                    if (StringUtils.isNotEmpty(component.getPath())) {
                        shareAttachmentUploadQueue.add(component.getPath());
                    }
                    RoomsPanel.getContext().updateRoomItem(roomId, 0, "[文件]发送中...", LocalDateTime.now(),ContactsTools.isMute(roomId),false);

                }
                default -> throw new IllegalStateException("Unexpected value: " + data);
            }

        }
        //上传队列中的文件
        if (isImageOrFile) {
            // 先上传第一个图片/文件
            String path;
            while((path = shareAttachmentUploadQueue.poll())!=null) {
                sendFileMessage(path);
                path = null;
            }
        }
        chatMessageEditorPanel.getEditor().setText("");
        RoomsPanel.getContext().scrollToPosition(0);
    }

    /**
     * 解析输入框中的输入数据
     *
     * @returnj
     */
    private List<Object> parseEditorInput() throws BadLocationException {
        List<Object> inputData = new ArrayList<>();

        Document doc = chatMessageEditorPanel.getEditor().getDocument();
        int count = doc.getRootElements()[0].getElementCount();

        // 是否是纯文本，如果发现有图片或附件，则不是纯文本
        boolean pureText = true;

        for (int i = 0; i < count; i++) {
            Element root = doc.getRootElements()[0].getElement(i);

            int elemCount = root.getElementCount();

            for (int j = 0; j < elemCount; j++) {
                    Element elem = root.getElement(j);
                    String elemName = elem.getName();
                    switch (elemName) {
                        case "content": {
                            int start = elem.getStartOffset();
                            int end = elem.getEndOffset();
                            String text = doc.getText(elem.getStartOffset(), end - start);
                            inputData.add(text);
                            break;
                        }
                        case "component": {
                            pureText = false;
                            Component component = StyleConstants.getComponent(elem.getAttributes());
                            inputData.add(component);
                            break;
                        }
                        case "icon": {
                            pureText = false;

                            ImageIcon icon = (ImageIcon) StyleConstants.getIcon(elem.getAttributes());

                            String pathAndCode = icon.getDescription();
                            if (pathAndCode.contains("&")){
                                String code = pathAndCode.substring(0,pathAndCode.indexOf("&"));
                                if (EmojiUtil.isWeChatEmoji(code)){
                                    inputData.add(code);
                                }else{
                                    inputData.add(icon);
                                }
                            }else{
                                inputData.add(icon);
                            }
                            break;
                        }
                    }
            }
        }

        // 如果是纯文本，直接返回整个文本，否则如果出消息中有换行符\n出现，那么每一行都会被解析成一句话，会造成一条消息被分散成多个消息发送
        if (pureText) {
            inputData.clear();
            inputData.add(chatMessageEditorPanel.getEditor().getText());
        }else{
            inputData = mergeConsecutiveStrings(inputData);
        }

        return inputData;
    }
    private  List<Object> mergeConsecutiveStrings(List<Object> inputList) {
        List<Object> mergedList = new ArrayList<>();

        StringBuilder currentString = null;
        for (Object element : inputList) {
            if (element instanceof String str) {
                if (currentString == null) {
                    currentString = new StringBuilder(str);
                } else {
                    currentString.append(str);
                }
            } else {
                if (currentString != null) {
                    mergedList.add(currentString.toString());
                    currentString = null;
                }
                mergedList.add(element);
            }
        }

        // Add the last merged string if there is one
        if (currentString != null) {
            mergedList.add(currentString.toString());
        }

        return mergedList;
    }


    /**
     * 通知数据改变，需要重绘整个列表
     */
    public void notifyDataSetChanged() {
        chatMessageViewerPanel.getMessageListView().setVisible(false);
        messageItems.clear();
        //TODO 不应该在这个线程
        chatMessageViewerPanel.setVisible(true);
        chatMessageEditorPanel.setVisible(true);
        chatMessageViewerPanel.getMessageListView().setVisible(true);

    }

    private void setListeners() {

        JTextPane editor = chatMessageEditorPanel.getEditor();
        Document document = editor.getDocument();

        editor.addKeyListener(new KeyAdapter() {
            @Override
            public void keyPressed(KeyEvent e) {
                // CTRL + 回车换行
                if (e.isControlDown() && e.getKeyCode() == KeyEvent.VK_ENTER) {
                    try {
                        document.insertString(editor.getCaretPosition(), "\n", null);
                    } catch (BadLocationException e1) {
                        log.error(e1.getMessage(), e);
                    }
                }

                // 回车发送消息
                else if (!e.isControlDown() && e.getKeyCode() == KeyEvent.VK_ENTER) {
                    try {
                        sendMessage();
                        e.consume();
                    } catch (BadLocationException ex) {
                        log.error(ex.getMessage(), ex);
                    }

                }

                // 输入@，弹出选择用户菜单
                else if (e.getKeyChar() == '@' && ContactsTools.isRoomContact(roomId)) {
                    Collection<String> values = recentSenderUser.values();
                    List<Contacts> memberlist = Core.getMemberMap().get(roomId)
                            .getMemberlist();
                    if (values.isEmpty() && !memberlist.isEmpty()) {
                        values = memberlist.subList(0, Math.min(5, memberlist.size()))
                                .stream().map(ContactsTools::getContactDisplayNameByUserName).toList();
                    }
                    remindUserDialog.addData(values, memberlist);
                    remindUserDialog.setVisible(true, editor);
                }

                // 输入退格键，删除最后一个@user
                else if (e.getKeyCode() == KeyEvent.VK_BACK_SPACE) {
                    String str = editor.getText();
                    if (str.matches(".*@\\w+\\s")) {
                        try {
                            int startPos = str.lastIndexOf("@");
                            String rmStr = str.substring(startPos);
                            editor.getDocument().remove(startPos + 1, rmStr.length() - 1);
                        } catch (BadLocationException e1) {
                            log.error(e1.getMessage(), e);
                        }
                    }
                }
            }

        });

        remindUserDialog.setListeners((usernames) -> {
            ExecutorServiceUtil.getGlobalExecutorService().submit(() -> {
                StringBuilder sb = new StringBuilder();
                for (SelectUserData username : usernames) {
                    sb.append("@").append(username.getDisplayName()).append(" ");
                }
                String at = sb.substring(1);
                SwingUtilities.invokeLater(() -> editor.replaceSelection(at));
            });
        });

        // 发送按钮
        chatMessageEditorPanel.getSendButton().addActionListener(e -> {
            try {
                sendMessage();
            } catch (BadLocationException ex) {
                log.error(ex.getMessage(), ex);
            }
        });

        // 上传文件按钮
        chatMessageEditorPanel.getUploadFileLabel().addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                JFileChooser fileChooser = FileChooserUtil.create();
                fileChooser.setDialogTitle("请选择上传文件或图片");
                fileChooser.setFileSelectionMode(JFileChooser.FILES_AND_DIRECTORIES);
                if (lastOpenDir != null) {
                    fileChooser.setCurrentDirectory(new File(lastOpenDir));
                }

                int i = fileChooser.showDialog(MainFrame.getContext(), "上传");
                if (i == JFileChooser.APPROVE_OPTION) {
                    File selectedFile = fileChooser.getSelectedFile();
                    if (selectedFile != null) {
                        String path = selectedFile.getAbsolutePath();
                        lastOpenDir = path;
                        sendFileMessage(path);
                        showSendingMessage();
                    }

                }
                super.mouseClicked(e);
            }
        });


    }


    /**
     * 更新已有消息
     *
     * @param lastMessage 消息
     */
    public void updateMessage(BaseMessageViewHolder viewHolder, Message lastMessage) {
        // 已有消息更新状态
        int pos = findMessagePositionInViewReverse(lastMessage.getId());
        if (pos > -1) {
            chatMessageViewerPanel.getMessageListView().notifyItemChanged(viewHolder, pos);
        }
    }

    public void setRevokeStatus(String id){
        int pos = findMessagePositionInViewReverse(id);
        if (pos > -1) {
            messageItems.get(pos).setRevoke(true);
            chatMessageViewerPanel.getMessageListView().notifyItemChanged(pos);
        }
    }

    /**
     * 发送文本消息
     *
     * @param content 消息内容
     */
    @Override
    public void sendTextMessage(String content)  {
        //更新房间列表
        RoomsPanel.getContext().updateRoomItem(roomId, 0, content+"[发送中...]",LocalDateTime.now(),ContactsTools.isMute(roomId),false);
        String msgId = MessageTools.randomMessageId();
        Message message = TextMessage.builder().isSend(false)
                .id(msgId)
                .content(content)
                .plaintext(content)
                .createTime(LocalDateTime.now())
                .fromUsername(Core.getUserName())
                .toUsername(roomId)
                .msgType(WxRespConstant.WXReceiveMsgCodeEnum.MSGTYPE_TEXT.getCode())
                .fromNickname(Core.getNickName())
                .progress(50)
                .messageTime(LocalDateTime.now())
                .deleted(false)
                .isSend(true)
                .isNeedToResend(false)
                .build();
        //绘制消息项
        BaseMessageViewHolder viewHolder = addMessageToEnd(message);
        ExecutorServiceUtil.getGlobalExecutorService().submit(() -> {
            WebWXSendMsgResponse wxSendMsgResponse = null;
            try {
                //后台发送消息
                 wxSendMsgResponse = MessageTools.sendMsgByUserId(message);
            } catch (Exception e) {
                log.error(e.getMessage(), e);
            }finally {
                WebWXSendMsgResponse finalWxSendMsgResponse = wxSendMsgResponse;
                SwingUtilities.invokeLater(() -> {

                    message.setProgress(100);
                    if (finalWxSendMsgResponse == null
                            || finalWxSendMsgResponse.getBaseResponse().getRet() != 0) {
                        message.setNeedToResend(true);
                        RoomsPanel.getContext().updateRoomItem(roomId, 0, content+"[发送失败]", LocalDateTime.now(),ContactsTools.isMute(roomId),false);

                    } else {
                        message.setNeedToResend(false);
                        RoomsPanel.getContext().updateRoomItem(roomId, 0, content, LocalDateTime.now(),ContactsTools.isMute(roomId),false);

                    }
                    updateMessage(viewHolder, message);
                });
            }

        });
    }
    /**
     * 发送文本消息
     *
     * @param imageIcon 表情
     */
    @Override
    public void sendEmojiMessage(ImageIcon imageIcon)  {
        //更新房间列表
        RoomsPanel.getContext().updateRoomItem(roomId, 0, "[表情][发送中...]",LocalDateTime.now(),ContactsTools.isMute(roomId),false);
        String msgId = MessageTools.randomMessageId();

        String pathAndCode = imageIcon.getDescription();
        String code = pathAndCode.substring(0,pathAndCode.indexOf("&"));
        String path = pathAndCode.substring(pathAndCode.indexOf("&file:/")+"&file:/".length());

        //绘制消息项
        Message messageView = ImageMessage.builder().isSend(false)
                .id(msgId)
                .content(code)
                .plaintext(code)
                .createTime(LocalDateTime.now())
                .fromUsername(Core.getUserName())
                .toUsername(roomId)
                .msgType(WxRespConstant.WXReceiveMsgCodeEnum.MSGTYPE_IMAGE.getCode())
                .fromNickname(Core.getNickName())
                .progress(50)
                .messageTime(LocalDateTime.now())
                .deleted(false)
                .isSend(true)
                .filePath(path)
                .slavePath(path)
                .imgWidth(imageIcon.getIconWidth())
                .imgHeight(imageIcon.getIconHeight())
                .isNeedToResend(false)
                .build();

        BaseMessageViewHolder viewHolder = addMessageToEnd(messageView);

        ExecutorServiceUtil.getGlobalExecutorService().submit(() -> {
            WebWXSendMsgResponse wxSendMsgResponse = null;
            try{
                //后台发送消息
                wxSendMsgResponse = MessageTools.sendMsgByUserId(TextMessage.builder().isSend(false)
                        .id(msgId)
                        .content(code)
                        .plaintext(code)
                        .createTime(LocalDateTime.now())
                        .fromUsername(Core.getUserName())
                        .toUsername(roomId)
                        .msgType(WxRespConstant.WXReceiveMsgCodeEnum.MSGTYPE_TEXT.getCode())
                        .fromNickname(Core.getNickName())
                        .progress(50)
                        .messageTime(LocalDateTime.now())
                        .deleted(false)
                        .isSend(true)
                        .isNeedToResend(false)
                        .build());
            }catch (Exception e){
                log.error(e.getMessage(), e);
            }finally {
                WebWXSendMsgResponse finalWxSendMsgResponse = wxSendMsgResponse;
                SwingUtilities.invokeLater(() -> {
                    messageView.setProgress(100);
                    if (finalWxSendMsgResponse == null
                            || finalWxSendMsgResponse.getBaseResponse().getRet() != 0) {
                        messageView.setNeedToResend(true);
                        RoomsPanel.getContext().updateRoomItem(roomId, 0, "[发送失败]", LocalDateTime.now(),ContactsTools.isMute(roomId),false);

                    } else {
                        messageView.setNeedToResend(false);
                        RoomsPanel.getContext().updateRoomItem(roomId, 0, "[表情]", LocalDateTime.now(),ContactsTools.isMute(roomId),false);

                    }
                    updateMessage(viewHolder, messageView);
                });
            }
        });
    }
    private void showSendingMessage() {
        RoomsPanel.getContext().updateRoomItem(roomId, 0, "[发送中...]", LocalDateTime.now(),ContactsTools.isMute(roomId),false);
    }

    /**
     * 倒序查找指定的消息在消息列表中的位置中的位置
     *
     * @param messageId
     * @return 查找成功，返回该消息在消息列表中的位置，否则返回-1
     */
    private int findMessagePositionInViewReverse(String messageId) {
        for (int i = messageItems.size() - 1; i >= 0; i--) {
            // 找到消息列表中对应的消息
            if (messageId.equals(messageItems.get(i).getId())) {
                return i;
            }
        }

        return -1;
    }

    /**
     * 上传文件
     *
     * @param uploadFilename
     */
    @Override
    public void sendFileMessage(String uploadFilename) {
        String msgId = MessageTools.randomMessageId();
        File file = new File(uploadFilename);
        if (!file.exists()) {
            JOptionPane.showMessageDialog(null, "文件不存在", "上传失败", JOptionPane.ERROR_MESSAGE);
        }

        int i = uploadFilename.lastIndexOf(".");
        WxRespConstant.WXReceiveMsgCodeEnum msgType = WxRespConstant.WXReceiveMsgCodeEnum.MSGTYPE_APP;
        WxRespConstant.WXReceiveMsgCodeOfAppEnum fileOfAppType = WxRespConstant.WXReceiveMsgCodeOfAppEnum.FILE;
        if (i != -1) {
            String mime = MimeTypeUtil.getMime(uploadFilename.substring(i));
            if (mime == null) {
                msgType = WxRespConstant.WXReceiveMsgCodeEnum.MSGTYPE_APP;
            } else if (mime.startsWith("image/")) {
                msgType = WxRespConstant.WXReceiveMsgCodeEnum.MSGTYPE_IMAGE;
            } else if (mime.startsWith("video/")) {
                msgType = WxRespConstant.WXReceiveMsgCodeEnum.MSGTYPE_VIDEO;
            }
        }

        String fileName = uploadFilename.substring(uploadFilename.lastIndexOf(File.separator) + 1); // 文件名
        final WxRespConstant.WXReceiveMsgCodeEnum finalMsgType = msgType;

        switch (msgType) {
            case MSGTYPE_IMAGE: {
                Dimension imageSize = IconUtil.getImageSize(uploadFilename);
                Message imageMessage = ImageMessage.builder()
                        .desc(fileName)
                        .id(msgId)
                        .filePath(uploadFilename)
                        .slavePath(uploadFilename)
                        .imgWidth(imageSize.width)
                        .msgType(finalMsgType.getCode())
                        .imgHeight(imageSize.height).build();
                sendFileMessage(imageMessage, msgId, uploadFilename, finalMsgType, file);
                break;
            }
            case MSGTYPE_VIDEO: {
                // 解析视频元数据会启动 FFmpeg 解码，文件越大耗时越久，放到后台线程，避免冻结界面
                ExecutorServiceUtil.getGlobalExecutorService().execute(() -> {
                    int maxHeight = MessageVideoViewHolder.maxHeight;
                    int maxWidth = MessageVideoViewHolder.maxWidth;
                    MediaUtil.VideoInfo videoBaseInfo = MediaUtil.getVideoInfoSlow(file);
                    Dimension scaleDimen = IconUtil.getScaleDimension(videoBaseInfo.width(), videoBaseInfo.height(), maxWidth, maxHeight);
                    String picPath = WechatConfiguration.getInstance().getBasePath() + "/slave_path/" + msgId + ".pic.png";
                    Message videoMessage = VideoMessage.builder()
                            .filePath(uploadFilename)
                            .fileSize(file.length())
                            .id(msgId)
                            .imgWidth(scaleDimen.width)
                            .imgHeight(scaleDimen.height)
                            .playLength(videoBaseInfo.durationSeconds())
                            .msgType(finalMsgType.getCode())
                            .slavePath(picPath)
                            .build();

                    //异步下载
                    DownloadTask<MediaUtil.VideoInfo> downloadTask = new DownloadTask<>();
                    downloadTask.setTaskId(picPath);
                    downloadTask.setType(DownloadType.GenerateVideoPic);
                    downloadTask.setVideoPath(file.getAbsolutePath());
                    downloadTask.setMaxHeight(maxHeight);
                    downloadTask.setMaxWidth(maxWidth);
                    downloadTask.setVideoPicPath(picPath);
                    DownloadManager.submit(downloadTask);

                    // 回到 EDT 插入消息并发起上传
                    SwingUtilities.invokeLater(() -> sendFileMessage(videoMessage, msgId, uploadFilename, finalMsgType, file));
                });
                break;
            }
            case MSGTYPE_APP: {
                Message appMessage = FileOfAppMessage.builder()
                        .filePath(uploadFilename)
                        .fileSize(file.length())
                        .id(msgId)
                        .msgType(finalMsgType.getCode())
                        .appMsgType(fileOfAppType.getType())
                        .desc(fileName)
                        .fileName(fileName).build();
                sendFileMessage(appMessage, msgId, uploadFilename, finalMsgType, file);
                break;
            }
            default:
                log.error("不支持的消息类型");
        }
    }

    /**
     * 消息对象构建完成后：填充公共字段、插入会话面板并异步上传
     * 必须在 EDT 上调用（视频元数据解析已提前放到后台线程）
     */
    private void sendFileMessage(Message message, String msgId, String uploadFilename,
                                 WxRespConstant.WXReceiveMsgCodeEnum msgType, File file) {
        String fileName = uploadFilename.substring(uploadFilename.lastIndexOf(File.separator) + 1);
        message.setPlaintext("[文件]"+fileName);
        message.setPlainName(Core.getUserSelf().getNickname());
        message.setId(msgId);
        message.setProgress(0);
        message.setToUsername(roomId);
        message.setFromUsername(Core.getUserName());
        message.setMessageTime(LocalDateTime.now());
        //添加消息 到面板
        BaseMessageViewHolder viewHolder = addMessageToEnd(message);

        Message finalMessage = message;
        WxRespConstant.WXReceiveMsgCodeEnum finalMsgType = msgType;
        new SwingWorker<Void, Long>() {
            private WebWXSendMsgResponse wxSendMsgResponse;
            @Override
            protected Void doInBackground() throws Exception {

                //文件上传回调函数
                UploadTaskCallback callback = new UploadTaskCallback() {
                    @Override
                    public void onTaskSuccess(long curr, long size) {

                        publish(curr, size);
                    }

                    @Override
                    public void onTaskError() {
                    }
                };
                //发送消息 等待回调
                finalMessage.setThreadId(Thread.currentThread().threadId());
                wxSendMsgResponse = MessageTools.sendMsgByUserId(finalMessage, callback);
                return null;

            }

            @Override
            protected void process(List<Long> chunks) {
                Long curr = chunks.get(chunks.size() - 2);
                Long size = chunks.getLast();
                int progress = (int) (((curr * 1.0f) / size) * 100);
                // 上传完成
                if (progress == 100) {
                    RoomsPanel.getContext().updateRoomItem(roomId, 0, finalMessage.getPlaintext(), LocalDateTime.now(),ContactsTools.isMute(roomId),false);
                }
                if (viewHolder != null) {
                    finalMessage.setProgress(progress);
                    switch (finalMsgType) {
                        case MSGTYPE_VIDEO: {
                            MessageRightVideoViewHolder holder = (MessageRightVideoViewHolder) viewHolder;
                            holder.sendingProgress.setVisible(progress < 100);
                            if (progress>=100){
                                //防止抖动，设置为0隐藏
                                holder.progressBar.setValue(0);
                            }else{
                                holder.progressBar.setValue(progress);
                            }
                            break;
                        }
                        default:
                        case MSGTYPE_APP: {
                            MessageRightAttachmentViewHolder holder = (MessageRightAttachmentViewHolder) viewHolder;

                            // 隐藏"等待上传"，并显示进度条
                            holder.progressBar.setVisible(progress < 100);
                            holder.progressBar.setValue(progress);

                            if (progress >= 100) {
                                holder.sizeLabel.setText(FileUtil.fileSizeString(uploadFilename));
                            }else{
                                float v = (curr * 1.0f) / size;
                                long length = file.length();
                                long v1 = (long)(v * length);
                                holder.sizeLabel.setText(FileUtil.fileSizeString(v1)+"/"+FileUtil.fileSizeString(uploadFilename));
                            }
                        }
                        break;
                        case MSGTYPE_IMAGE: {
                            MessageRightImageViewHolder holder = (MessageRightImageViewHolder) viewHolder;
                            holder.sendingProgress.setVisible(progress < 100);
                            break;
                        }

                    }

                }

            }

            @Override
            protected void done() {
                finalMessage.setProgress(100);
                if (wxSendMsgResponse == null
                        || wxSendMsgResponse.getBaseResponse().getRet() != 0) {
                    finalMessage.setNeedToResend(true);
                    if (wxSendMsgResponse != null) {
                        JOptionPane.showMessageDialog(null, wxSendMsgResponse.getBaseResponse().getRet(), "上传失败", JOptionPane.ERROR_MESSAGE);
                    }else{
                        JOptionPane.showMessageDialog(null, "wxSendMsgResponse is null.", "上传失败", JOptionPane.ERROR_MESSAGE);
                    }
                } else {
                    finalMessage.setNeedToResend(false);
                }
                updateMessage(viewHolder, finalMessage);
                if (finalMessage instanceof AppMessage appMessage) {
                    MessageTools.getMapPasue().remove(appMessage.getFilePath());
                }

            }
        }.execute();


    }


    /**
     * 添加一条消息到消息列表最后
     *
     * @param messageItem 消息
     */
    public BaseMessageViewHolder addMessageToEnd(Message messageItem) {
        if (messageItem.isGroup()) {
            recentSenderUser.put(messageItem.getFromMemberOfGroupUsername(), messageItem.getFromMemberOfGroupNickname());
        }
//        if (messageItems.size() > PAGE_LENGTH) {
//            this.messageItems.removeFirst();
//            chatMessageViewerPanel.getMessageListView().getContentPanel().remove(0);
//        }
        this.messageItems.add(messageItem);
        BaseMessageViewHolder holder = chatMessageViewerPanel.getMessageListView().notifyItemInserted(messageItems.size() - 1, true);
        // 只有当滚动条在最底部最，新消到来后才自动滚动到底部
        JScrollBar scrollBar = chatMessageViewerPanel.getMessageListView().getVerticalScrollBar();
        if (scrollBar.getValue() == (scrollBar.getModel().getMaximum() - scrollBar.getModel().getExtent())) {
            chatMessageViewerPanel.getMessageListView().setAutoScrollToBottom();
        }
        if (MainFrame.getContext().isActive()) {
            RoomsPanel.getContext().hasRead(roomId);
        }
        return holder;
    }


    /**
     * 删除消息
     *
     */
    public void deleteMessage(String messageId) {
        int pos = findMessagePositionInViewReverse(messageId);
        if (pos > -1) {
            messageItems.remove(pos);
            chatMessageViewerPanel.getMessageListView().notifyItemRemoved(pos);
        }
    }

    /**
     * 粘贴
     */
    public void paste() {
        chatMessageEditorPanel.getEditor().paste();
        chatMessageEditorPanel.getEditor().requestFocus();
    }

    public void clearMsgItem() {
        SwingUtilities.invokeLater(() -> {

            if (!MainFrame.getContext().isActive() ||
                    (MainFrame.getContext().isActive() && !ChatPanelContainer.getCurrRoomId().equals(roomId))) {
                if (messageItems.size() > PAGE_LENGTH) {
                    int count = messageItems.size() - PAGE_LENGTH;
                        log.info("清理消息项：{} for {}", count,ContactsTools.getContactDisplayNameByUserName(roomId));
                        messageItems.subList(0, count).clear();
                        chatMessageViewerPanel.getMessageListView().notifyItemRemoved(0, count);

                }
                if (chatMessageViewerPanel.getMessageListView().getContentPanel().getComponentCount() > PAGE_LENGTH) {
                    int count = chatMessageViewerPanel.getMessageListView().getContentPanel().getComponentCount() - PAGE_LENGTH;
                    log.info("清理消息项(component)：{} for {}", count,ContactsTools.getContactDisplayNameByUserName(roomId));
                    chatMessageViewerPanel.getMessageListView().notifyItemRemoved(0, count);

                }
            }
        });
    }
}
