package cn.shu.wechat.swing.adapter.message;

import cn.shu.wechat.api.ContactsTools;
import cn.shu.wechat.constant.DownloadStatus;
import cn.shu.wechat.constant.DownloadType;
import cn.shu.wechat.constant.WxRespConstant;
import cn.shu.wechat.core.Core;
import cn.shu.wechat.dto.request.msg.url.WXMsgUrl;
import cn.shu.wechat.dto.response.sync.AddMsgList;
import cn.shu.wechat.entity.Contacts;
import cn.shu.wechat.entity.Message;
import cn.shu.wechat.entity.subtype.*;
import cn.shu.wechat.mapper.MessageMapper;
import cn.shu.wechat.service.VoiceAsrService;
import cn.shu.wechat.swing.adapter.BaseAdapter;
import cn.shu.wechat.swing.adapter.ViewHolder;
import cn.shu.wechat.swing.adapter.message.app.MessageAppViewHolder;
import cn.shu.wechat.swing.adapter.message.app.attachment.MessageAttachmentViewHolder;
import cn.shu.wechat.swing.adapter.message.app.attachment.MessageLeftAttachmentViewHolder;
import cn.shu.wechat.swing.adapter.message.app.attachment.MessageRightAttachmentViewHolder;
import cn.shu.wechat.swing.adapter.message.app.card.MessageContactsCardOfAppViewHolder;
import cn.shu.wechat.swing.adapter.message.app.card.MessageLeftContactsCardOfAppViewHolder;
import cn.shu.wechat.swing.adapter.message.app.card.MessageRightContactsCardOfAppViewHolder;
import cn.shu.wechat.swing.adapter.message.app.link.MessageLeftLinkOfAppViewHolder;
import cn.shu.wechat.swing.adapter.message.app.link.MessageLinkOfAppViewHolder;
import cn.shu.wechat.swing.adapter.message.app.link.MessageRightLinkOfAppViewHolder;
import cn.shu.wechat.swing.adapter.message.app.program.MessageLeftProgramOfAppViewHolder;
import cn.shu.wechat.swing.adapter.message.app.program.MessageProgramOfAppViewHolder;
import cn.shu.wechat.swing.adapter.message.app.program.MessageRightProgramOfAppViewHolder;
import cn.shu.wechat.swing.adapter.message.image.MessageLeftImageViewHolder;
import cn.shu.wechat.swing.adapter.message.image.MessageRightImageViewHolder;
import cn.shu.wechat.swing.adapter.message.map.MessageLeftMapViewHolder;
import cn.shu.wechat.swing.adapter.message.map.MessageMapViewHolder;
import cn.shu.wechat.swing.adapter.message.map.MessageRightMapViewHolder;
import cn.shu.wechat.swing.adapter.message.system.MessageSystemMessageViewHolder;
import cn.shu.wechat.swing.adapter.message.text.MessageLeftTextViewHolder;
import cn.shu.wechat.swing.adapter.message.text.MessageRightTextViewHolder;
import cn.shu.wechat.swing.adapter.message.video.MessageLeftVideoViewHolder;
import cn.shu.wechat.swing.adapter.message.video.MessageRightVideoViewHolder;
import cn.shu.wechat.swing.adapter.message.video.MessageVideoViewHolder;
import cn.shu.wechat.swing.adapter.message.voice.MessageLeftVoiceViewHolder;
import cn.shu.wechat.swing.adapter.message.voice.MessageRightVoiceViewHolder;
import cn.shu.wechat.swing.adapter.message.voice.MessageVoiceViewHolder;
import cn.shu.wechat.swing.components.RCListView;
import cn.shu.wechat.swing.components.UserInfoPopup;
import cn.shu.wechat.swing.components.message.MessageImageLabel;
import cn.shu.wechat.swing.components.message.MessagePopupMenu;
import cn.shu.wechat.swing.components.message.RCMessageBubble;
import cn.shu.wechat.swing.frames.ImageViewerFrame;
import cn.shu.wechat.swing.frames.MainFrame;
import cn.shu.wechat.swing.helper.AttachmentIconHelper;
import cn.shu.wechat.swing.helper.MessageViewHolderCacheHelper;
import cn.shu.wechat.swing.media.HeadLoadingSwingWorker;
import cn.shu.wechat.swing.media.Mp3Player;
import cn.shu.wechat.swing.media.VoicePlaybackListenerImpl;
import cn.shu.wechat.swing.panels.chat.ChatMessagePanel;
import cn.shu.wechat.task.DownloadManager;
import cn.shu.wechat.task.DownloadTask;
import cn.shu.wechat.utils.*;
import javazoom.jl.decoder.JavaLayerException;
import lombok.extern.log4j.Log4j2;
import org.apache.commons.lang3.StringUtils;
import org.apache.commons.text.StringEscapeUtils;

import javax.imageio.ImageIO;
import javax.swing.*;
import java.awt.*;
import java.awt.event.MouseEvent;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.FileNotFoundException;
import java.io.IOException;
import java.net.MalformedURLException;
import java.net.URI;
import java.net.URISyntaxException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;

/**
 * Created by 舒新胜 on 17-6-2.
 */
@Log4j2
public class MessageAdapter extends BaseAdapter<BaseMessageViewHolder> {
    private final List<Message> messageItems;
    private final RCListView<BaseMessageViewHolder, MessageAdapter> listView;
    private final AttachmentIconHelper attachmentIconHelper = new AttachmentIconHelper();
    private final Mp3Player player = new Mp3Player();

    private final MessagePopupMenu popupMenu = new MessagePopupMenu();
    private final ChatMessagePanel parent;

    private final MessageViewHolderCacheHelper messageViewHolderCacheHelper = MessageViewHolderCacheHelper.getMessageViewHolderCacheHelper();

    public MessageAdapter(ChatMessagePanel parent, List<Message> messageItems, RCListView<BaseMessageViewHolder, MessageAdapter> listView) {
        this.messageItems = messageItems;
        this.listView = listView;
        this.parent = parent;
        // 右键菜单“转文字”处理
        this.popupMenu.setAsrHandler(this::handleAsrMenuAction);
    }

    @Override
    public int getItemViewType(int position) {
        return messageItems.get(position).getMsgType();
    }

    @Override
    public int getItemSubViewType(int position) {
        Message message = messageItems.get(position);
        if (message instanceof AppMessage appMessage) {
            return appMessage.getAppMsgType();
        }else {
            return 0;
        }
    }

    @Override
    public boolean isGroup(int position) {
        return messageItems.get(position).getFromUsername().startsWith("@@");
    }

    @Override
    public BaseMessageViewHolder onCreateViewHolder(int viewType,int subViewType, int position) {
        Message messageItem = messageItems.get(position);
        boolean isSelf = Core.getUserName().equals(messageItem.getFromUsername());
        boolean isGroup = ContactsTools.isRoomContact(messageItem.getFromUsername());
        messageItem.setGroup(isGroup);
        switch (WxRespConstant.WXReceiveMsgCodeEnum.getByCode(viewType)) {
            case MSGTYPE_MAP:{
                if (isSelf){

                    return messageViewHolderCacheHelper.tryGetRightMapViewHolder((MapMessage) messageItem);
                }else {

                    return messageViewHolderCacheHelper.tryGetLeftMapViewHolder((MapMessage) messageItem);
                }
            }
            case MSGTYPE_VERIFYMSG:
            case MSGTYPE_SHARECARD:{
                if (isSelf) {
                    return new MessageRightContactsCardOfAppViewHolder();
                } else {
                    return new MessageLeftContactsCardOfAppViewHolder(messageItem.isGroup());
                }
            }

            case MSGTYPE_RECALLED:
            case MSGTYPE_SYS:
            case MSGTYPE_STATUSNOTIFY: {

                return messageViewHolderCacheHelper.tryGetSystemMessageViewHolder();
            }
            default:
            case MSGTYPE_TEXT: {
                if (isSelf) {
                    return messageViewHolderCacheHelper.tryGetRightTextViewHolder();
                } else {

                    return messageViewHolderCacheHelper.tryGetLeftTextViewHolder(messageItem);
                }
            }
            case MSGTYPE_IMAGE:
            case MSGTYPE_EMOTICON: {
                if (isSelf) {
                    return messageViewHolderCacheHelper.tryGetRightImageViewHolder((ImageMessage) messageItem);
                } else {

                    return messageViewHolderCacheHelper.tryGetLeftImageViewHolder((ImageMessage)messageItem);
                }
            }
            case MSGTYPE_VIDEO:{
                if (isSelf) {

                    return messageViewHolderCacheHelper.tryGetRightVideoViewHolder((VideoMessage) messageItem);
                } else {

                    return messageViewHolderCacheHelper.tryGetLeftVideoViewHolder((VideoMessage)messageItem);
                }
            }
            case MSGTYPE_APP:{
               switch (WxRespConstant.WXReceiveMsgCodeOfAppEnum.getByCode(subViewType)){
                   case FILE:{
                       if (isSelf){

                           return messageViewHolderCacheHelper.tryGetRightAttachmentViewHolder();
                       }else {

                           return messageViewHolderCacheHelper.tryGetLeftAttachmentViewHolder(messageItem);
                       }
                   }

                   case MUSIC:
                   case LINK:{
                       if (isSelf){
                           return new MessageRightLinkOfAppViewHolder();

                       }else {
                           return new MessageLeftLinkOfAppViewHolder(messageItem.isGroup());
                       }
                   }
                   default:
                   case PICTURE:
                   case PROGRAM:{
                      if (isSelf){

                          return messageViewHolderCacheHelper.tryGetRightProgramOfAppViewHolder((AppMessage) messageItem);
                       }else {

                          return messageViewHolderCacheHelper.tryGetLeftProgramOfAppViewHolder((AppMessage) messageItem);
                       }
                   }

               }
            }

            case MSGTYPE_VOICE: {
                if (isSelf) {

                    return messageViewHolderCacheHelper.tryGetRightVoiceViewHolder();
                } else {

                    return messageViewHolderCacheHelper.tryGetLeftVoiceViewHolder(messageItem);
                }
            }

        }
    }

    @Override
    public void onBindViewHolder(BaseMessageViewHolder viewHolder, int position) {
        // long l = System.currentTimeMillis();
        final Message item = messageItems.get(position);
        Message preItem = position == 0 ? null : messageItems.get(position - 1);

       processTimeAndAvatar(item, preItem, viewHolder);
        if (item.isRevoke()){
            viewHolder.revoke.setVisible(true);
        }

        switch (viewHolder) {
            case MessageSystemMessageViewHolder messageSystemMessageViewHolder when item instanceof SystemMessage systemMessage ->
                    processSystemMessage(messageSystemMessageViewHolder, systemMessage);

            case MessageSystemMessageViewHolder messageSystemMessageViewHolder when item instanceof RecalledMessage recalledMessage ->
                    processSystemMessage(messageSystemMessageViewHolder, recalledMessage);

            case MessageRightTextViewHolder messageRightTextViewHolder when item instanceof TextMessage textMessage ->
                    processRightTextMessage(messageRightTextViewHolder, textMessage);

            case MessageLeftTextViewHolder messageLeftTextViewHolder when item instanceof TextMessage textMessage ->
                    processLeftTextMessage(messageLeftTextViewHolder, textMessage);

            case MessageRightImageViewHolder messageRightImageViewHolder when item instanceof ImageMessage imageMessage ->
                    processRightImageMessage(messageRightImageViewHolder, imageMessage);

            case MessageLeftVideoViewHolder messageLeftVideoViewHolder when item instanceof VideoMessage videoMessage ->
                    processLeftVideoMessage(messageLeftVideoViewHolder, videoMessage);

            case MessageRightVideoViewHolder messageRightVideoViewHolder when item instanceof VideoMessage videoMessage ->
                    processRightVideoMessage(messageRightVideoViewHolder, videoMessage);

            case MessageLeftVoiceViewHolder messageLeftVoiceViewHolder when item instanceof VoiceMessage voiceMessage ->
                    processLeftVoiceMessage(messageLeftVoiceViewHolder, voiceMessage);

            case MessageRightVoiceViewHolder messageRightVoiceViewHolder when item instanceof VoiceMessage voiceMessage ->
                    processRightVoiceMessage(messageRightVoiceViewHolder, voiceMessage);

            case MessageLeftImageViewHolder messageLeftImageViewHolder when item instanceof ImageMessage imageMessage ->
                    processLeftImageMessage(messageLeftImageViewHolder, imageMessage);

            case MessageRightAttachmentViewHolder messageRightAttachmentViewHolder when item instanceof FileMessage fileMessage ->
                    processRightAttachmentMessage(messageRightAttachmentViewHolder, fileMessage);

            case MessageLeftAttachmentViewHolder messageLeftAttachmentViewHolder when item instanceof FileMessage fileMessage ->
                    processLeftAttachmentMessage(messageLeftAttachmentViewHolder, fileMessage);

            case MessageRightLinkOfAppViewHolder messageRightLinkOfAppViewHolder when item instanceof LinkMessage linkMessage ->
                    processRightLinkMessage(messageRightLinkOfAppViewHolder, linkMessage);

            case MessageLeftLinkOfAppViewHolder messageLeftLinkOfAppViewHolder when item instanceof LinkMessage linkMessage ->
                    processLeftLinkMessage(messageLeftLinkOfAppViewHolder, linkMessage);

            case MessageRightMapViewHolder mapViewHolder when item instanceof MapMessage programMessage ->
                    processRightMapMessage(mapViewHolder, programMessage);

            case MessageLeftMapViewHolder mapViewHolder when item instanceof MapMessage programMessage ->
                    processLeftMapMessage(mapViewHolder, programMessage);


            case MessageRightProgramOfAppViewHolder messageRightProgramOfAppViewHolder when item instanceof AppMessage programMessage ->
                    processRightProgramOfAppMessage(messageRightProgramOfAppViewHolder, programMessage);

            case MessageLeftProgramOfAppViewHolder messageLeftProgramOfAppViewHolder when item instanceof AppMessage programMessage ->
                    processLeftProgramOfAppMessage(messageLeftProgramOfAppViewHolder, programMessage);

            case MessageRightContactsCardOfAppViewHolder messageRightContactsCardOfAppViewHolder when item instanceof ContactsCardMessage contactsCardMessage ->
                    processRightContactsCardOfAppMessage(messageRightContactsCardOfAppViewHolder, contactsCardMessage);
            case MessageLeftContactsCardOfAppViewHolder messageLeftContactsCardOfAppViewHolder when item instanceof ContactsCardMessage contactsCardMessage ->
                    processLeftContactsCardOfAppMessage(messageLeftContactsCardOfAppViewHolder, contactsCardMessage);
            default -> {
            }
        }
        //System.out.println((System.currentTimeMillis() - l)+"  "+item.getMsgType());
    }

    private void processLeftMapMessage(MessageMapViewHolder viewHolder, MapMessage item) {
        viewHolder.sender.setText(item.getPlainName());
        processMapMessage(viewHolder, item);
    }

    private void processRightMapMessage(MessageMapViewHolder viewHolder, MapMessage item) {

        processMapMessage(viewHolder, item);
    }

    private void processMapMessage(MessageMapViewHolder viewHolder, MapMessage item) {
        viewHolder.title.setText(item.getTitle());
        viewHolder.imageLabel.setIcon(IconUtil.getIcon(this, "/image/image_loading.gif"));
        viewHolder.desc.setText(item.getDesc());

        loadMessageImage(item,viewHolder);



        if (StringUtils.isNotEmpty(item.getUrl())) {
            //点击打开链接
            MessageMouseListener messageMouseListener = new MessageMouseListener() {
                @Override
                public void mouseClicked(MouseEvent e) {
                    if (e.getButton() == MouseEvent.BUTTON1) {
                        if (StringUtils.isNotEmpty(item.getUrl())) {
                            try {
                                Desktop.getDesktop().browse(new URI(item.getUrl()));
                            } catch (IOException | URISyntaxException ioException) {
                                log.error(e);
                            }
                        }
                    }
                }
            };
            viewHolder.imageLabel.addMouseListener(messageMouseListener);
            viewHolder.messageBubble.addMouseListener(messageMouseListener);
            viewHolder.title.addMouseListener(messageMouseListener);
        }
        // 绑定右键菜单
        attachPopupMenu(viewHolder, item);

    }

    /**
     * 消息图片加载入口：
     * 1. 优先加载缩略图 slavePath
     * 2. 缩略图失败，加载全图 filePath
     * 3. 全图失败，用 thumbUrl 下载缩略图到 slavePath 再显示
     */
    private void loadMessageImage(MapMessage item, MessageMapViewHolder viewHolder) {
        String slavePath = item.getSlavePath(); // 缩略图本地路径
        String filePath = item.getFilePath();   // 全图本地路径

        // 1. 优先缩略图
        if (StringUtils.isNotEmpty(slavePath)) {
            DownloadManager.completableFuture(slavePath)
                    .thenAccept(response -> {
                        try {
                            File thumb = new File(slavePath);
                            if (!thumb.isFile() || thumb.length() == 0) {
                                throw new IllegalStateException("缩略图文件不可读: " + slavePath);
                            }
                            // 缩略图保持原样显示；如果要统一尺寸，可改成 IconUtil.cropCenter(...)
                            ImageIcon icon = new ImageIcon(slavePath);
                            SwingUtilities.invokeLater(() -> viewHolder.imageLabel.setIcon(icon));
                        } catch (Exception e) {
                            throw new CompletionException(e);
                        }
                    })
                    .exceptionally(ex -> {
                        log.warn("缩略图加载失败，回退全图: {}", filePath, ex);
                        loadFullImage(item, viewHolder);
                        return null;
                    });
            return;
        }

        // 2. 没有缩略图，直接走全图
        loadFullImage(item, viewHolder);
    }

    /**
     * 加载全图 filePath，失败则回退下载缩略图。
     */
    private void loadFullImage(MapMessage item, MessageMapViewHolder viewHolder) {
        String filePath = item.getFilePath();
        if (StringUtils.isEmpty(filePath)) {
            downloadThumbImage(item, viewHolder);
            return;
        }

        DownloadManager.completableFuture(filePath)
                .thenAccept(response -> {
                    try {
                        File full = new File(filePath);
                        if (!full.isFile() || full.length() == 0) {
                            throw new IllegalStateException("全图文件不可读: " + filePath);
                        }
                        ImageIcon icon = IconUtil.cropCenter(
                                filePath,
                                MessageProgramOfAppViewHolder.maxWidth,
                                MessageProgramOfAppViewHolder.maxHeight);
                        SwingUtilities.invokeLater(() -> viewHolder.imageLabel.setIcon(icon));
                    } catch (Exception e) {
                        throw new CompletionException(e);
                    }
                })
                .exceptionally(ex -> {
                    log.warn("全图加载失败，回退下载缩略图: {}", filePath, ex);
                    downloadThumbImage(item, viewHolder);
                    return null;
                });
    }

    /**
     * 最终兜底：用 thumbUrl 下载缩略图到 slavePath，再显示。
     * 注意：必须写到缩略图路径，不能写 filePath，否则会污染全图缓存。
     */
    private void downloadThumbImage(MapMessage item, MessageMapViewHolder viewHolder) {
        String thumbUrl = item.getThumbUrl();
        String slavePath = item.getSlavePath();

        if (StringUtils.isEmpty(thumbUrl) || StringUtils.isEmpty(item.getFilePath())) {
            log.warn("缩略图 fallback 跳过，thumbUrl 或 slavePath 为空, thumbUrl={}, slavePath={}",
                    thumbUrl, slavePath);
            return;
        }

        ExecutorServiceUtil.getGlobalExecutorService().submit(() -> {
            try {
                AddMsgList addMsgList = new AddMsgList();
                addMsgList.setContent(thumbUrl);
                addMsgList.setMsgType(WxRespConstant.WXReceiveMsgCodeEnum.MSGTYPE_MAP.getCode());

                DownloadTask<AddMsgList> downloadTask = new DownloadTask<>(addMsgList, null);
                downloadTask.setType(DownloadType.FN);
                // 关键：缩略图写到缩略图路径
                downloadTask.setDestPath(item.getFilePath());
                DownloadManager.submitAwait(downloadTask);

                File thumb = new File(item.getFilePath());
                if (thumb.isFile() && thumb.length() > 0 ) {
                    if (StringUtils.isNotEmpty(slavePath)){
                        IconUtil.cropCenterToPath(item.getFilePath(),slavePath,MessageMapViewHolder.maxWidth,MessageMapViewHolder.maxHeight);
                        ImageIcon icon = new ImageIcon(slavePath);
                        SwingUtilities.invokeLater(() -> viewHolder.imageLabel.setIcon(icon));
                    }else{
                        ImageIcon icon = new ImageIcon(item.getFilePath());
                        SwingUtilities.invokeLater(() -> viewHolder.imageLabel.setIcon(icon));
                    }
                }
            } catch (Exception e) {
                log.error("缩略图下载失败: {}", thumbUrl, e);
            }
        });
    }


    private void processLeftProgramOfAppMessage(MessageLeftProgramOfAppViewHolder viewHolder, AppMessage item) {
        viewHolder.sender.setText(item.getPlainName());
        processProgramOfAppMessage(viewHolder,item);
    }

    private void processRightProgramOfAppMessage(MessageProgramOfAppViewHolder viewHolder, AppMessage item) {

        processProgramOfAppMessage(viewHolder,item);
    }

    private void processProgramOfAppMessage(MessageProgramOfAppViewHolder viewHolder, AppMessage item) {
        viewHolder.title.setText(item.getTitle());
        viewHolder.sourceName.setText(item.getSourceName());
        if (StringUtils.isNotEmpty(item.getSourceIconUrl())){
            ExecutorServiceUtil.getGlobalExecutorService().submit(() -> {
                try {
                    ImageIcon imageIcon = new ImageIcon(URI.create(item.getSourceIconUrl()).toURL());
                    IconUtil.preferredImageSize(imageIcon, 16, 16);
                    SwingUtilities.invokeLater(() -> viewHolder.sourceIcon.setIcon(imageIcon));
                } catch (MalformedURLException e) {
                    throw new RuntimeException(e);
                }
            });
        }

        viewHolder.imageLabel.setIcon(IconUtil.getIcon(this, "/image/image_loading.gif"));
        String taskIdSlave = DownloadTask.buildTaskId(DownloadType.ImgByteByMsgID, item.getMsgId(), WXMsgUrl.SLAVE_TYPE);
        String taskIdBig = DownloadTask.buildTaskId(DownloadType.ImgByteByMsgID, item.getMsgId(), WXMsgUrl.BIG_TYPE);
        if (DownloadManager.containsTask(taskIdSlave)) {

            DownloadManager.<byte[]>completableFuture(taskIdSlave).thenCompose(res -> {
                if (res == null && DownloadManager.containsTask(taskIdBig)) {
                    return DownloadManager.completableFuture(taskIdBig);
                } else {
                    return CompletableFuture.completedFuture(res);
                }
            }).thenAccept(bytes->{
                SwingUtilities.invokeLater(()->process(item, viewHolder, bytes));
            });

        } else if (DownloadManager.containsTask(taskIdBig)) {
            DownloadManager.<byte[]>completableFuture(taskIdBig).thenCompose(res -> {
                if (res == null && DownloadManager.containsTask(taskIdSlave)) {
                    return DownloadManager.completableFuture(taskIdSlave);
                } else {
                    return CompletableFuture.completedFuture(res);
                }
            }).thenAccept(bytes->{
                SwingUtilities.invokeLater(()->process(item, viewHolder, bytes));
            });
        } else if (StringUtils.isNotEmpty(item.getFilePath())
                    && Files.exists(Path.of(item.getFilePath()))) {
                DownloadManager.completableFuture(item.getFilePath())
                        .handle((result, ex) -> {
                            ImageIcon imageIcon = new ImageIcon(item.getFilePath());
                            IconUtil.preferredImageSize(imageIcon,
                                    MessageProgramOfAppViewHolder.maxWidth,
                                    MessageProgramOfAppViewHolder.maxHeight);
                            SwingUtilities.invokeLater(() -> viewHolder.imageLabel.setIcon(imageIcon));
                            return null; // handle 必须返回值
                        });

            } else if (StringUtils.isNotEmpty(item.getThumbUrl())) {
                ExecutorServiceUtil.getGlobalExecutorService().submit(() -> {
                    try {
                        ImageIcon imageIcon = new ImageIcon(URI.create((item.getThumbUrl())).toURL());
                        SwingUtilities.invokeLater(() -> viewHolder.imageLabel.setIcon(imageIcon));
                    } catch (MalformedURLException e) {
                        throw new RuntimeException(e);
                    }
                });
        }  else {

                DownloadTask<byte[]> downloadTask = new DownloadTask<>();
                downloadTask.setMsgId(item.getMsgId());
                downloadTask.setTaskId(item.getMsgId() + WXMsgUrl.BIG_TYPE);
                downloadTask.setType(DownloadType.ImgByteByMsgID);
                downloadTask.setResourceType(WXMsgUrl.BIG_TYPE);
                DownloadManager.submit(downloadTask).thenCompose(bytes->{
                    if (bytes == null || bytes.length == 0) {
                        downloadTask.setResourceType(WXMsgUrl.SLAVE_TYPE);
                        downloadTask.setTaskId(item.getMsgId() + WXMsgUrl.SLAVE_TYPE);
                        return DownloadManager.submit(downloadTask);
                    }else{
                        return CompletableFuture.completedFuture(bytes);
                    }
                }).thenAccept(bytes->{
                    SwingUtilities.invokeLater(()->process(item, viewHolder, bytes));
                });

        }



        if (StringUtils.isNotEmpty(item.getUrl())) {
            //点击打开链接
            MessageMouseListener messageMouseListener = new MessageMouseListener() {
                @Override
                public void mouseClicked(MouseEvent e) {
                    if (e.getButton() == MouseEvent.BUTTON1) {
                        if (StringUtils.isNotEmpty(item.getUrl())) {
                            try {
                                Desktop.getDesktop().browse(new URI(item.getUrl()));
                            } catch (IOException | URISyntaxException ioException) {
                                log.error(e);
                            }
                        }
                    }
                }
            };
            viewHolder.messageBubble.addMouseListener(messageMouseListener);
            viewHolder.title.addMouseListener(messageMouseListener);
            viewHolder.sourceName.addMouseListener(messageMouseListener);
            viewHolder.contentPanel.addMouseListener(messageMouseListener);
            viewHolder.sourceIcon.addMouseListener(messageMouseListener);
        }
        // 绑定右键菜单
        attachPopupMenu(viewHolder, item);

    }

    private void process(AppMessage item, MessageProgramOfAppViewHolder appViewHolder, byte[] secondBytes) {
        if (secondBytes == null) return;
        ImageIcon imageIcon = null;
        if (IconUtil.isGIF(secondBytes)) {
            imageIcon = IconUtil.preferredGifSize(secondBytes, item.getImgWidth(), item.getImgHeight(),MessageProgramOfAppViewHolder.maxWidth,MessageProgramOfAppViewHolder.maxHeight);
        } else {
            imageIcon = new ImageIcon(secondBytes);
            IconUtil.preferredImageSize(imageIcon,MessageProgramOfAppViewHolder.maxWidth,MessageProgramOfAppViewHolder.maxHeight);
        }
        if (imageIcon != null) {
            ImageIcon finalImageIcon = imageIcon;
            SwingUtilities.invokeLater(() -> appViewHolder.imageLabel.setIcon(finalImageIcon));
        }
    }

    /**
     * 处理系统消息
     *
     * @param holder
     * @param item
     */
    private void processSystemMessage(MessageSystemMessageViewHolder holder, SystemMessage item) {
        holder.text.setText(item.getPlaintext());
    }

    /**
     * 其它用户的附件消息
     *
     * @param holder
     * @param item
     */
    private void processLeftAttachmentMessage(MessageLeftAttachmentViewHolder holder, FileMessage item) {


        updateFileDownloadProgress(holder, item);

        setAttachmentClickListener(holder, item);

        listView.setScrollHiddenOnMouseLeave(holder.messageBubble);

        // 绑定右键菜单
        attachPopupMenu(holder, item);
    }

    /**
     * 自己发送的附件消息
     *
     * @param holder
     * @param item
     */
    private void processRightAttachmentMessage(MessageRightAttachmentViewHolder holder, FileMessage item) {

        if (item.getProgress() == 0 || item.getProgress() == 100) {
            holder.progressBar.setVisible(false);
        }

        updateFileDownloadProgress(holder, item);



        // 判断是否显示重发按钮
        if (item.isNeedToResend()) {
            holder.sizeLabel.setVisible(false);
            holder.progressBar.setVisible(false);
            holder.resend.setVisible(true);
        } else {
            holder.resend.setVisible(false);
        }

        if (holder.resend.getMouseListeners().length<=1) {
            holder.resend.addMouseListener(new MessageMouseListener() {
                @Override
                public void mouseClicked(MouseEvent e) {
                    ChatUtil.deleteMessage(item);
                    parent.sendFileMessage(item.getFilePath());

                    super.mouseClicked(e);
                }
            });
        }

        setAttachmentClickListener(holder, item);
        if (item.getProgress() >= 100 ) {
            if (DownloadManager.containsTask(item.getFilePath())) {
                holder.sizeLabel.setText("0/" + FileUtil.fileSizeString(item.getFileSize()));
            } else {
                holder.sizeLabel.setText(FileUtil.fileSizeString(item.getFileSize()));
            }
        }else if (item.getProgress() > 0) {
            holder.sizeLabel.setText("0/"+ FileUtil.fileSizeString(item.getFileSize()));
        } else {
            holder.sizeLabel.setText("0/"+ FileUtil.fileSizeString(item.getFileSize()));
        }

        // 绑定右键菜单
        attachPopupMenu(holder, item);

        listView.setScrollHiddenOnMouseLeave(holder.messageBubble);
    }

    /**
     * 更新下载文件进度
     * @param holder
     * @param item
     */
    private void updateFileDownloadProgress(MessageAttachmentViewHolder holder, FileMessage item) {
        holder.sizeLabel.setText("0/" + FileUtil.fileSizeString(item.getFileSize()));
        String filePath = item.getFilePath();

        ImageIcon attachmentTypeIcon = attachmentIconHelper.getImageIcon(filePath);
        holder.attachmentIcon.setIcon(attachmentTypeIcon);
        holder.attachmentTitle.setText(item.getFileName());

        if (new File(item.getFilePath()).length() == item.getFileSize()) {
            //已经下载成功
            holder.sizeLabel.setText(FileUtil.fileSizeString(item.getFileSize()));
            return;
        }

        if (!DownloadManager.containsTask(item.getFilePath())) {
            return;
        }

        holder.progressBar.setValue(1);
        holder.progressBar.setVisible(true);
        holder.sizeLabel.setText("0/" + FileUtil.fileSizeString(item.getFileSize()));

        BlockingQueue<Long> progress = DownloadManager.getProcessLinkedBlockingDeque(item.getFilePath());
        new SwingWorker<Object, Long>() {
            long p;
            @Override
            protected Object doInBackground() throws Exception {
                //已下载字节数
                while (true) {
                    List<Long> batch = new ArrayList<>();
                    // 先阻塞式获取一个，确保有数据
                    batch.add(progress.take());
                    // 总共最多获取10个
                    progress.drainTo(batch, 9);
                    p = batch.getLast();
                    if (p == 0) {
                        //完成
                        break;
                    }
                    if (p == -1) {
                        //失败
                        break;
                    }
                    publish(p);
                }
                return null;
            }

            @Override
            protected void process(List<Long> chunks) {
                Long loadedSize = chunks.getFirst();
                int progress = (int) (((loadedSize * 1.0f) / item.getFileSize()) * 100);
                if (progress>=100){
                    holder.progressBar.setValue(100);
                    holder.progressBar.setVisible(false);
                }
                holder.sizeLabel.setText(FileUtil.fileSizeString(loadedSize)+"/"+FileUtil.fileSizeString(item.getFileSize()));
                holder.progressBar.setValue(progress);
                super.process(chunks);
            }

            @Override
            protected void done() {
                super.done();
                if (p == -1) {
                    holder.progressBar.setVisible(false);
                    holder.sizeLabel.setText("下载失败");
                } else {
                    holder.progressBar.setValue(100);
                    holder.progressBar.setVisible(false);
                    holder.sizeLabel.setText(FileUtil.fileSizeString(item.getFileSize()));
                }

            }
        }.execute();
    }
    /**
     * 设置附件点击监听
     *
     * @param viewHolder
     * @param item
     */
    private void setAttachmentClickListener(MessageAttachmentViewHolder viewHolder, FileMessage item) {
        MessageMouseListener listener = new MessageMouseListener() {
            @Override
            public void mouseReleased(MouseEvent e) {
                if (e.getButton() == MouseEvent.BUTTON1) {
                    FileUtil.openFileWithDefaultApplication(item.getFilePath());
                }
            }
        };

        viewHolder.attachmentIcon.addMouseListener(listener);
        viewHolder.sizeLabel.addMouseListener(listener);
        viewHolder.attachmentTitle.addMouseListener(listener);
    }


    /**
     * 对方发送的图片
     *
     * @param holder
     * @param item
     */
    private void processLeftImageMessage(MessageLeftImageViewHolder holder, ImageMessage item) {


        processImage(item, holder.image);

        listView.setScrollHiddenOnMouseLeave(holder.image);

        // 绑定右键菜单
        attachPopupMenu(holder, item);
    }

    /**
     * 处理 对方 发送的语音消息
     *
     * @param holder
     * @param item
     */
    private void processLeftVoiceMessage(MessageLeftVoiceViewHolder holder, VoiceMessage item) {

        processVoice(item, holder);
        if (StringUtils.isNotEmpty(item.getVoiceText())){
            holder.removeUnreadPoint();
        }
        attachPopupMenu(holder, item);

    }

    /**
     * 自己发送的语音消息
     *
     * @param holder
     * @param item
     */
    private void processRightVoiceMessage(MessageRightVoiceViewHolder holder, VoiceMessage item) {
        processVoice(item, holder);
        attachPopupMenu(holder, item);

    }

    /**
     * 处理语音消息
     *
     * @param item
     * @param holder
     */
    private void processVoice(VoiceMessage item, MessageVoiceViewHolder holder) {

        holder.messageBubble.tag = item;
// 设置语音时长（单位为秒，四舍五入）
        long voiceDurationSec = Math.max(1, Math.round(item.getVoiceLength() / 1000.0)); // 最少显示1秒
        holder.durationText.setText(voiceDurationSec + "");
        if (StringUtils.isNotEmpty(item.getVoiceText())){
            holder.asrPanel.setVisible(true);
            holder.asrTextArea.setText(item.getVoiceText());
        }
// 根据语音长度设置 padding（撑出视觉宽度）
        int minPadding = 5;   // px
        int maxPadding = 80;   // px
        int padding = (int) Math.clamp(voiceDurationSec * 5, minPadding, maxPadding);
        holder.gapText.setText(""); // 清空文字内容
        holder.gapText.setPreferredSize(new Dimension(padding, 1));


        //播放语音
        MessageMouseListener messageMouseListener = new MessageMouseListener() {

            @Override
            public void mouseReleased(MouseEvent e) {

                if (e.getButton() == MouseEvent.BUTTON1) {

                    String voicePath = item.getFilePath();
                    File file = new File(voicePath);
                    if (!file.exists()) {
                        DownloadStatus status = DownloadManager.getStatus(voicePath);
                        if (status == DownloadStatus.RUNNING) {
                            JOptionPane.showMessageDialog(null, "下载中...", "打开失败", JOptionPane.ERROR_MESSAGE);
                        } else if (status != DownloadStatus.SUCCESS) {
                            JOptionPane.showMessageDialog(null, "下载失败", "打开失败", JOptionPane.ERROR_MESSAGE);
                        }
                    } else {
                        try {
                            //TODO 为什么 VoicePlaybackListenerImpl这个对象被作为GC ROOT不能释放
                            player.play(voicePath, new VoicePlaybackListenerImpl(holder, Math.toIntExact(item.getVoiceLength())));
                        } catch (JavaLayerException | FileNotFoundException ex) {
                            log.error(ex.getMessage(), e);
                            JOptionPane.showMessageDialog(null, ex.getMessage(), "播放失败", JOptionPane.ERROR_MESSAGE);
                        }

                    }

                }
                super.mouseReleased(e);
            }
        };
        holder.messageBubble.addMouseListener(messageMouseListener);

        holder.durationText.addMouseListener(messageMouseListener);
        holder.voiceImgLabel.addMouseListener(messageMouseListener);
        holder.unitLabel.addMouseListener(messageMouseListener);
        holder.gapText.addMouseListener(messageMouseListener);

        // 重置转文字状态（由右键菜单触发）
        resetAsrState(holder);
    }

    /**
     * 重置语音消息的转文字展示状态
     */
    private void resetAsrState(MessageVoiceViewHolder holder) {
        holder.asrStatus = 0;
        holder.asrPanel.setVisible(false);
    }

    /**
     * 右键菜单“转文字”处理
     *
     * @param item    语音消息
     * @param invoker 触发菜单的组件
     */
    private void handleAsrMenuAction(VoiceMessage item, Component invoker) {
        MessageVoiceViewHolder holder =
                (MessageVoiceViewHolder) SwingUtilities.getAncestorOfClass(MessageVoiceViewHolder.class, invoker);
        if (holder == null) {
            return;
        }

        // 防重复点击
        if (holder.asrStatus == 1) {
            return;
        }

        String voicePath = item.getFilePath();
        File file = new File(voicePath);
        if (!file.exists()) {
            DownloadStatus status = DownloadManager.getStatus(voicePath);
            if (status == DownloadStatus.RUNNING) {
                JOptionPane.showMessageDialog(null, "语音下载中，请稍后再试", "提示", JOptionPane.INFORMATION_MESSAGE);
            } else {
                JOptionPane.showMessageDialog(null, "语音文件不存在", "转文字失败", JOptionPane.ERROR_MESSAGE);
            }
            return;
        }

        holder.asrStatus = 1;
        holder.asrPanel.setVisible(true);
        holder.asrTextArea.setText("识别中，请稍候...");
        refreshHolderLayout(holder);

        VoiceAsrService asrService = SpringContextHolder.getBean(VoiceAsrService.class);

        asrService.recognize(voicePath,
                // 中间更新（实时增量显示）
                text -> SwingUtilities.invokeLater(() -> {
                    holder.asrTextArea.setText(text.isEmpty() ? "识别中，请稍候..." : text);
                    refreshHolderLayout(holder);
                }),
                // 完成回调
                fullText -> SwingUtilities.invokeLater(() -> {
                    holder.asrStatus = 2;
                    if (fullText != null && !fullText.isEmpty()) {
                        holder.asrTextArea.setText(fullText);
                        holder.removeUnreadPoint();
                        // 转换结果存入数据库 voice_text 字段
                        saveTranscribedText(item, fullText);
                    } else {
                        holder.asrTextArea.setText("未识别到语音内容");
                    }
                    refreshHolderLayout(holder);
                }),
                // 错误回调
                errMsg -> SwingUtilities.invokeLater(() -> {
                    holder.asrStatus = 0;
                    holder.asrTextArea.setText("识别失败：" + errMsg);
                    holder.asrPanel.setVisible(true);
                    refreshHolderLayout(holder);
                })
        );
    }

    /**
     * 刷新 ViewHolder 布局以适应动态显示/隐藏的组件
     */
    private void refreshHolderLayout(MessageVoiceViewHolder holder) {
        holder.revalidate();
        holder.repaint();
        Container parent = holder.getParent();
        if (parent != null) {
            parent.revalidate();
            parent.repaint();
        }
    }

    /**
     * 获取语音消息已存的转写文本
     */
    private String getTranscribedText(VoiceMessage item) {
        String voiceText = item.getVoiceText();
        return StringUtils.isBlank(voiceText) ? null : voiceText;
    }

    /**
     * 将语音转文字结果存入数据库的 voice_text 字段
     */
    private void saveTranscribedText(VoiceMessage item, String text) {
        if (StringUtils.isBlank(text) || StringUtils.isBlank(item.getId())) {
            return;
        }
        // 同步更新内存对象，避免本次会话重复转换
        item.setVoiceText(text);
        ExecutorServiceUtil.getGlobalExecutorService().submit(() -> {
            try {
                VoiceMessage record = new VoiceMessage();
                record.setId(item.getId());
                record.setVoiceText(text);
                SpringContextHolder.getBean(MessageMapper.class).updateByPrimaryKeySelective(record);
            } catch (Exception e) {
                log.error("语音转文字结果保存失败", e);
            }
        });
    }

    /**
     * 对方发送的图片
     *
     * @param holder
     * @param item
     */
    private void processLeftVideoMessage(MessageLeftVideoViewHolder holder, VideoMessage item) {


        try {
            processVideo(item
                    , holder.timeLabel
                    , holder.playImgLabel
                    , holder.slaveImgLabel
                    , holder.contentLayeredPane);
        } catch (IOException e) {
            log.error(e.getMessage(), e);
        }
        holder.contentLayeredPane.setTag(item);
        listView.setScrollHiddenOnMouseLeave(holder.contentLayeredPane);

        // 绑定右键菜单
        attachPopupMenu(holder, item);
    }

    /**
     * 对方发送的图片
     *
     * @param holder
     * @param item
     */
    private void processRightVideoMessage(MessageRightVideoViewHolder holder, VideoMessage item) {
        try {
            processVideo(item
                    , holder.timeLabel
                    , holder.playImgLabel
                    , holder.slaveImgLabel
                    , holder.contentLayeredPane);
        } catch (IOException e) {
            log.error(e.getMessage(), e);
        }
        holder.contentLayeredPane.setTag(item);
        listView.setScrollHiddenOnMouseLeave(holder.contentLayeredPane);
        // 判断是否显示重发按钮
        holder.resend.setVisible(item.isNeedToResend());


        if (holder.resend.getMouseListeners().length<=1) {
            holder.resend.addMouseListener(new MessageMouseListener() {
                @Override
                public void mouseClicked(MouseEvent e) {
                    ChatUtil.deleteMessage(item);
                    parent.sendFileMessage(item.getFilePath());

                    super.mouseClicked(e);
                }
            });
        }
        // 绑定右键菜单
        attachPopupMenu(holder, item);
    }

    /**
     * 我发送的图片
     *
     * @param holder
     * @param item
     */
    private void processRightImageMessage(MessageRightImageViewHolder holder, ImageMessage item) {

        processImage(item, holder.image);
        holder.sendingProgress.setVisible(item.getProgress() != 100);


        // 判断是否显示重发按钮
        holder.resend.setVisible(item.isNeedToResend());
        if (holder.resend.getMouseListeners().length<=1) {
            holder.resend.addMouseListener(new MessageMouseListener() {
                @Override
                public void mouseClicked(MouseEvent e) {
                    ChatUtil.deleteMessage(item);
                    parent.sendFileMessage(item.getFilePath());

                    super.mouseClicked(e);
                }
            });
        }

        // 绑定右键菜单
        attachPopupMenu(holder, item);

        listView.setScrollHiddenOnMouseLeave(holder.image);
    }

    /**
     * 返回时间格式化后的表示
     *
     * @param totalSeconds 秒
     */
    public static String getSecString(long totalSeconds) {
        long hours = totalSeconds / 3600;
        long minutes = (totalSeconds % 3600) / 60;
        long seconds = totalSeconds % 60;

        if (hours > 0) {
            return String.format("%d:%02d:%02d", hours, minutes, seconds);
        } else {
            return String.format("%d:%02d", minutes, seconds);
        }
    }

    /**
     * 处理视频
     *
     * @param item 消息项
     * @throws IOException 视频缩略图读取异常
     */
    private void processVideo(VideoMessage item, JLabel timeLabel, JLabel playImgLabel, JLabel slaveImgLabel, JComponent videoComponent) throws IOException {
        //#############判断缩略图是否下载完成#########################

            slaveImgLabel.setIcon(IconUtil.getIcon(this, "/image/image_loading.gif"));
            if (!DownloadManager.containsTask(item.getSlavePath())){
                File file = new File(item.getSlavePath());
                if (!file.exists()) {
                    return;
                }
            }
            ExecutorServiceUtil.getGlobalExecutorService().submit(new Runnable() {
                @Override
                public void run() {
                    //等待下载完成
                    final String slaveImgPath = item.getSlavePath();
                    DownloadManager.awaitDownload(slaveImgPath,1000*60*2);
                    timeLabel.setText(getSecString(item.getPlayLength()));
                    File file = new File(slaveImgPath);
                    if (!file.exists()) {
                        return;
                    }
                    try {
                        Image scaledImageByHeight = IconUtil.getScaledImageByMax(ImageIO.read(file),MessageRightVideoViewHolder.maxWidth, MessageRightVideoViewHolder.maxHeight);
                        ImageIcon imageIcon = new ImageIcon(scaledImageByHeight);
                        IconUtil.preferredImageSize(imageIcon,MessageRightVideoViewHolder.maxWidth, MessageRightVideoViewHolder.maxHeight);
                        SwingUtilities.invokeLater(() -> {
                            slaveImgLabel.setIcon(imageIcon);
                        });
                    } catch (IOException e) {
                        log.error(e.getMessage(), e);
                    }


                    //缩放后的图像宽高
                    Dimension scaleDimension = IconUtil.getScaleDimension(item.getImgWidth()
                            , item.getImgHeight(), MessageRightVideoViewHolder.maxWidth, MessageRightVideoViewHolder.maxHeight);
                    //播放按钮不能高于图像宽高
                    ImageIcon playImg = IconUtil.getIcon(this, "/image/play48.png");
                    IconUtil.preferredImageSize(playImg,scaleDimension.width-10,scaleDimension.height-10);

                    SwingUtilities.invokeLater(() -> {
                        playImgLabel.setIcon(playImg);
                    });


                }
            });


        // 当点击视频时，使用默认程序打开图片
        videoComponent.addMouseListener(new MessageMouseListener() {
            @Override
            public void mouseReleased(MouseEvent e) {
                if (e.getButton() == MouseEvent.BUTTON1) {

                    DownloadStatus status = DownloadManager.getStatus(item.getFilePath());
                    if (status == DownloadStatus.RUNNING) {
                        JOptionPane.showMessageDialog(MainFrame.getContext(), "下载中...", "文件不存在", JOptionPane.WARNING_MESSAGE);
                        super.mouseReleased(e);
                        return;
                    }
                    FileUtil.openFileWithDefaultApplication(item.getFilePath());
                }
                super.mouseReleased(e);
            }
        });
    }

    /**
     * 处理图片消息
     *
     * @param item
     * @param imageLabel
     */
    private void processImage(ImageMessage item, MessageImageLabel imageLabel) {
        //显示加载中
        ImageIcon imageIcon = IconUtil.getIcon(this, "/image/image_loading.gif");
        imageLabel.setIcon(imageIcon);
        String filePath = item.getSlavePath();
        if (StringUtils.isEmpty(filePath)) {
            filePath = item.getFilePath();
        }
        final String finalPath = filePath;
        imageLabel.setTag(item);

        ExecutorServiceUtil.getGlobalExecutorService().submit(new Runnable() {
            @Override
            public void run() {
                //阻塞
                DownloadManager.awaitDownload(finalPath,1000*60*2);
                File file = new File(finalPath);

                ImageIcon imageIcon = null;
                if (file.length() > 0) {

                    if (item.getImgHeight()==0 || item.getImgWidth()==0) {
                        imageIcon = IconUtil.getIconFromFile(file);
                        item.setImgWidth(imageIcon.getIconWidth());
                        item.setImgHeight(imageIcon.getIconHeight());
                    }

                    if (IconUtil.isGIFByFile(finalPath)) {
                        imageIcon = IconUtil.preferredGifSize(finalPath, item.getImgWidth(), item.getImgHeight(),MessageRightImageViewHolder.maxWidth,MessageRightImageViewHolder.maxHeight);
                    } else {
                        if (imageIcon == null) {
                            imageIcon = IconUtil.getIconFromFile(file);
                        }
                        IconUtil.preferredImageSize(imageIcon,MessageRightImageViewHolder.maxWidth,MessageRightImageViewHolder.maxHeight);
                    }
                }
                ImageIcon finalImageIcon = imageIcon;
                SwingUtilities.invokeLater(new Runnable() {
                    @Override
                    public void run() {
                        if (finalImageIcon == null) {
                            imageLabel.setIcon(null);
                            imageLabel.setText("[不支持的表情消息，请在手机上查看]");
                            return;
                        }
                        imageLabel.setPreferredSize(new Dimension(finalImageIcon.getIconWidth(), finalImageIcon.getIconHeight()));
                        imageLabel.setIcon(finalImageIcon);
                        // 当点击图片时，使用默认程序打开图片
                        imageLabel.addMouseListener(new MessageMouseListener() {
                            @Override
                            public void mouseClicked(MouseEvent e) {
                                File file = new File(item.getFilePath());
                                if (IconUtil.isGIFByFile(item.getFilePath())) {
                                    FileUtil.openFileWithDefaultApplication(item.getFilePath());
                                } else {
                                    if (file.exists() ) {
                                        //小图片 用自带图片查看器
                                        try {
                                            ImageViewerFrame.topShow(item.getFilePath());
                                        } catch (IOException ex) {
                                            log.error(ex.getMessage(), ex);
                                        }
                                    } else {
                                        FileUtil.openFileWithDefaultApplication(item.getFilePath());
                                    }
                                }

                                super.mouseClicked(e);
                            }
                        });
                    }
                });

        };

    });
    }

    /**
     * 处理 我发送的文本消息
     *
     * @param holder
     * @param item
     */
    private void processRightTextMessage(MessageRightTextViewHolder holder, final TextMessage item) {

        holder.text.setText(item.getPlaintext());

        holder.text.setTag(item);

        //holder.text.setCaretPosition(holder.text.getDocument().getLength());
        //holder.text.insertIcon(IconUtil.getIcon(this, "/image/smile.png", 18,18));

        //processMessageContent(holder.messageText, item);
        //registerMessageTextListener(holder.messageText, item);


        if (item.isNeedToResend()) {
            holder.sendingProgress.setVisible(false);
            holder.resend.setVisible(true);
        } else {
            holder.resend.setVisible(false);
            // 如果是刚发送的消息，显示正在发送进度条
            holder.sendingProgress.setVisible(item.getProgress() != 100);
        }
        //TODO 通过数量来看后期可能会有BUG
        //TODO 例如其它地方多增加了一个mouseListener
        if (holder.resend.getMouseListeners().length<=1){
            holder.resend.addMouseListener(new MessageMouseListener() {
                @Override
                public void mouseClicked(MouseEvent e) {
                    ChatUtil.deleteMessage(item);
                    parent.sendTextMessage(item.getContent());
                    super.mouseClicked(e);
                }
            });
        }


        // 绑定右键菜单
        attachPopupMenu(holder, item);

    }

    /**
     * 处理 对方 发送的文本消息
     *
     * @param holder
     * @param item
     */
    private void processLeftTextMessage(MessageLeftTextViewHolder holder, final TextMessage item) {


        holder.text.setText(item.getPlaintext() == null ? "[空消息]" : item.getPlaintext());
        holder.text.setTag(item);

        attachPopupMenu(holder, item);
    }

    private void processLeftLinkMessage(MessageLeftLinkOfAppViewHolder viewHolder, LinkMessage item) {
        processLinkMessage(viewHolder, item);
        attachPopupMenu(viewHolder, item);
    }

    private void processRightLinkMessage(MessageLinkOfAppViewHolder viewHolder, LinkMessage item) {
        processLinkMessage(viewHolder, item);
        attachPopupMenu(viewHolder, item);
    }

    private void processLeftContactsCardOfAppMessage(MessageLeftContactsCardOfAppViewHolder viewHolder, ContactsCardMessage item) {
        processContactsCardMessage(viewHolder, item);

        attachPopupMenu(viewHolder, item);
    }

    private void processRightContactsCardOfAppMessage(MessageRightContactsCardOfAppViewHolder viewHolder, ContactsCardMessage item) {
        processContactsCardMessage(viewHolder, item);
        attachPopupMenu(viewHolder, item);
    }

    private void processContactsCardMessage(MessageContactsCardOfAppViewHolder cardOfAppViewHolder, ContactsCardMessage item) {
        cardOfAppViewHolder.desc.setText("WechatId：\t"+item.getContactsAlias()
                +"\n\n地区：\t"+item.getContactsProvince()
        +" "+item.getContactsCity());
        cardOfAppViewHolder.title.setText(item.getContactsNickName());
        cardOfAppViewHolder.sourceName.setText("联系人卡片");

        ExecutorServiceUtil.getGlobalExecutorService().submit(() -> {
            if (StringUtils.isNotEmpty(item.getThumbUrl())) {
                try {
                    BufferedImage image = ImageIO.read(URI.create(item.getThumbUrl()).toURL());
                    if (image != null) {
                        ImageIcon imageIcon = new ImageIcon(IconUtil.preferredImageSize(image, MessageContactsCardOfAppViewHolder.THUMB_WIDTH, MessageContactsCardOfAppViewHolder.THUMB_HEIGHT));
                        SwingUtilities.invokeLater(() ->
                                cardOfAppViewHolder.icon.setIcon(imageIcon));

                    }
                } catch (IOException e) {
                    log.error(e.getMessage(), e);
                }

            } else {
                DownloadTask<BufferedImage> downloadTask = new DownloadTask<>();
                downloadTask.setMsgId(item.getMsgId());
                downloadTask.setResourceType(WXMsgUrl.SLAVE_TYPE);
                downloadTask.setTaskId(item.getMsgId() + WXMsgUrl.SLAVE_TYPE);
                downloadTask.setType(DownloadType.ImgByMsgID);
                BufferedImage image = DownloadManager.submitAwait(downloadTask);
                if (image!=null){
                    ImageIcon imageIcon = new ImageIcon(IconUtil.preferredImageSize(image, MessageLinkOfAppViewHolder.THUMB_WIDTH, MessageLinkOfAppViewHolder.THUMB_HEIGHT));
                    SwingUtilities.invokeLater(() ->
                            cardOfAppViewHolder.icon.setIcon(imageIcon));
                }
            }

        });

       final Contacts contacts = Contacts.builder()
                .sex(item.getContactsSex())
                .province(item.getContactsProvince())
                .city(item.getContactsCity())
                .signature("")
                .remarkname("")
                .username(item.getContactsUserName())
                .headimgurl(item.getContactsHeadImgUrl())
               .ticket(item.getContactsTicket())
                .nickname(item.getContactsNickName()).build();
        //点击打开链接
        MessageMouseListener messageMouseListener = new MessageMouseListener() {
            @Override
            public void mouseClicked(MouseEvent e) {

                UserInfoPopup instance = UserInfoPopup.getInstance();
                instance.setContacts(contacts);
                instance.show(e.getComponent(), e.getX(), e.getY());
                super.mouseClicked(e);
            }
        };
        cardOfAppViewHolder.title.addMouseListener(messageMouseListener);
        cardOfAppViewHolder.desc.addMouseListener(messageMouseListener);
        cardOfAppViewHolder.icon.addMouseListener(messageMouseListener);
        cardOfAppViewHolder.contentPanel.addMouseListener(messageMouseListener);
        cardOfAppViewHolder.messageBubble.addMouseListener(messageMouseListener);

    }

    private void processLinkMessage(MessageLinkOfAppViewHolder linkViewHolder, LinkMessage item) {
        linkViewHolder.desc.setText(StringEscapeUtils.unescapeHtml4(item.getDesc()));
        linkViewHolder.title.setText(item.getTitle());
        linkViewHolder.icon.setIcon(IconUtil.getIcon(this, "/image/image_loading.gif"));
        linkViewHolder.sourceName.setText(item.getSourceName());


        ExecutorServiceUtil.getGlobalExecutorService().submit(new Runnable() {
            @Override
            public void run() {
                if (StringUtils.isNotEmpty(item.getThumbUrl())) {
                    try {
                        BufferedImage image = ImageIO.read(URI.create(item.getThumbUrl()).toURL());
                        if (image != null) {
                            ImageIcon imageIcon = new ImageIcon(IconUtil.preferredImageSize(image, MessageLinkOfAppViewHolder.THUMB_WIDTH,MessageLinkOfAppViewHolder.THUMB_HEIGHT));
                            SwingUtilities.invokeLater(() -> {
                                linkViewHolder.icon.setIcon(imageIcon);
                                //有图片时缩短宽度，让其与无图的Panel尽量一致
                               // linkViewHolder.desc.setColumns(16);
                            });
                        }
                    } catch (IOException e) {
                        throw new RuntimeException(e);
                    }

                }else{
                    DownloadTask<BufferedImage> downloadTask = new DownloadTask<>();
                    downloadTask.setMsgId(item.getMsgId());
                    downloadTask.setResourceType(WXMsgUrl.SLAVE_TYPE);
                    downloadTask.setTaskId(item.getMsgId()+WXMsgUrl.SLAVE_TYPE);
                    downloadTask.setType(DownloadType.ImgByMsgID);
                    BufferedImage image = DownloadManager.submitAwait(downloadTask);
                    if (image != null) {
                        SwingUtilities.invokeLater(() -> {
                            linkViewHolder.icon.setIcon(new ImageIcon(IconUtil.preferredImageSize(image, MessageLinkOfAppViewHolder.THUMB_WIDTH,MessageLinkOfAppViewHolder.THUMB_HEIGHT)));
                            //有图片时缩短宽度，让其与无图的Panel尽量一致
                           // linkViewHolder.desc.setColumns(16);
                        });
                    }
                }

            }
        });


        //点击打开链接
        MessageMouseListener messageMouseListener = new MessageMouseListener() {
            @Override
            public void mouseClicked(MouseEvent e) {
                if (e.getButton() == MouseEvent.BUTTON1) {
                    if (StringUtils.isNotEmpty(item.getUrl())) {
                        try {
                            Desktop.getDesktop().browse(new URI(item.getUrl()));
                        } catch (IOException | URISyntaxException ioException) {
                            log.error(ioException.getMessage(), ioException);
                        }
                    }
                }
            }
        };

        linkViewHolder.messageBubble.addMouseListener(messageMouseListener);
        linkViewHolder.title.addMouseListener(messageMouseListener);
        linkViewHolder.desc.addMouseListener(messageMouseListener);
        linkViewHolder.icon.addMouseListener(messageMouseListener);
        linkViewHolder.contentPanel.addMouseListener(messageMouseListener);
        listView.setScrollHiddenOnMouseLeave(linkViewHolder.messageBubble);
    }

    /**
     * 处理消息发送时间 以及 消息发送者头像
     *
     * @param item
     * @param preItem
     * @param holder
     */
    private void processTimeAndAvatar(Message item, Message preItem, BaseMessageViewHolder holder) {
        LocalDateTime messageTime = item.getMessageTime();
        if (messageTime == null) {
            messageTime = item.getCreateTime();
            item.setMessageTime(messageTime);
        }
        if (ContactsTools.isRoomContact(item.getFromUsername())){
            if (StringUtils.isNotEmpty(item.getPlainName())) {
                holder.sender.setText(item.getPlainName());
            }else if (StringUtils.isNotEmpty(item.getFromMemberOfGroupDisplayname())){
                holder.sender.setText(item.getFromMemberOfGroupDisplayname());
            } else if (StringUtils.isNotEmpty(item.getFromMemberOfGroupNickname())){
                holder.sender.setText(item.getFromMemberOfGroupNickname());
            }else{
                holder.sender.setText("");
            }
        }else{
          //  holder.sender.setText(item.getPlainName());
        }

        // 如果当前消息的时间与上条消息时间相差大于1分钟，则显示当前消息的时间
        if (preItem != null) {

            if (preItem.getMessageTime() == null) {
                preItem.setMessageTime(item.getCreateTime());
            }

            if (DateUtils.inTheSameMinute(messageTime
                    , preItem.getMessageTime())) {
                holder.time.setVisible(false);
            } else {
                holder.time.setVisible(true);
                holder.time.setText(DateUtils.diff(messageTime, true));
            }
        }else if(item.getPreMessageTime() != null){

            if (DateUtils.inTheSameMinute(messageTime
                    , item.getPreMessageTime())) {
                holder.time.setVisible(false);
            } else {
                holder.time.setVisible(true);
                holder.time.setText(DateUtils.diff(messageTime, true));
            }
        }

        else {
            holder.time.setVisible(true);
            holder.time.setText(DateUtils.diff(messageTime, true));
        }

        String senderId = ContactsTools.isRoomContact(item.getFromUsername()) && !item.getFromUsername().equals(Core.getUserName()) ? item.getFromMemberOfGroupUsername()
                : item.getFromUsername();

        String roomId = item.getFromUsername();
        if (roomId.equals(Core.getUserName())) {
            roomId = item.getToUsername();
        }

        if (holder.avatar!=null){
            if (roomId.equals(senderId)) {
                new HeadLoadingSwingWorker(holder.avatar,roomId).loadAvatar();
            }else{
                new HeadLoadingSwingWorker(holder.avatar,roomId,senderId).loadAvatar();

            }
            bindAvatarAction(holder.avatar, item,senderId,roomId);
        }

    }


    private void bindAvatarAction(JLabel avatarLabel, Message item,String senderId,String roomId) {

        avatarLabel.addMouseListener(new MessageMouseListener() {
            @Override
            public void mouseClicked(MouseEvent e) {
                Contacts contacts = null;
                if (item.isGroup()) {
                    contacts = ContactsTools.getMemberOfGroup(roomId, senderId);
                } else {
                    contacts = Core.getMemberMap().get(senderId);
                }
                if (contacts == null) {
                    return;
                }
                contacts.setGroupName(roomId);
                UserInfoPopup instance = UserInfoPopup.getInstance();
                instance.setContacts(contacts);
                instance.show(e.getComponent(), e.getX(), e.getY());

                super.mouseClicked(e);
            }
        });
    }

    @Override
    public int getCount() {
        return messageItems.size();
    }

    private void attachPopupMenu(BaseMessageViewHolder viewHolder, Message item) {
        JComponent contentComponent = null;
        RCMessageBubble messageBubble = null;
        WxRespConstant.WXReceiveMsgCodeEnum typeEnum = WxRespConstant.WXReceiveMsgCodeEnum.getByCode(item.getMsgType());
        boolean isSelf = Core.getUserName().equals(item.getFromUsername());
        switch (typeEnum) {
            case MSGTYPE_TEXT: {
                if (isSelf) {
                    MessageRightTextViewHolder holder = (MessageRightTextViewHolder) viewHolder;
                    contentComponent = holder.text;
                    holder.text.setTag(item);
                    holder.messageBubble.tag = item;
                    messageBubble = holder.messageBubble;

                } else {
                    MessageLeftTextViewHolder holder = (MessageLeftTextViewHolder) viewHolder;
                    contentComponent = holder.text;
                    messageBubble = holder.messageBubble;
                    holder.text.setTag(item);
                    holder.messageBubble.tag = item;

                }
                break;
            }
            case MSGTYPE_IMAGE:
            case MSGTYPE_EMOTICON:{
                if (isSelf){
                    MessageRightImageViewHolder holder = (MessageRightImageViewHolder) viewHolder;
                    contentComponent = holder.image;
                }else{
                    MessageLeftImageViewHolder holder = (MessageLeftImageViewHolder) viewHolder;
                    contentComponent = holder.image;
                    holder.image.setTag(item);

                }
                break;
            }
            case MSGTYPE_VIDEO:{
                    MessageVideoViewHolder holder = (MessageVideoViewHolder) viewHolder;
                    contentComponent = holder.contentLayeredPane;
                 holder.contentLayeredPane.setTag(item);
                break;
            }
            case MSGTYPE_VOICE:{
               if (isSelf){
                   MessageRightVoiceViewHolder holder = (MessageRightVoiceViewHolder) viewHolder;
                   messageBubble = holder.messageBubble;
                   holder.messageBubble.tag = item;
                }else {
                   MessageLeftVoiceViewHolder holder = (MessageLeftVoiceViewHolder) viewHolder;
                   messageBubble = holder.messageBubble;
                   holder.messageBubble.tag = item;

                }
                break;
            }
            case MSGTYPE_APP:{
                switch (WxRespConstant.WXReceiveMsgCodeOfAppEnum.getByCode(((AppMessage)item).getAppMsgType())){

                    case FILE:{
                        if (isSelf){
                            MessageRightAttachmentViewHolder holder = (MessageRightAttachmentViewHolder) viewHolder;
                            messageBubble = holder.messageBubble;
                            contentComponent = holder.attachmentTitle;
                            holder.attachmentTitle.setTag(item);
                            holder.messageBubble.tag = item;

                        }else {
                            MessageLeftAttachmentViewHolder holder = (MessageLeftAttachmentViewHolder) viewHolder;
                            messageBubble = holder.messageBubble;
                            contentComponent = holder.attachmentIcon;
                            holder.attachmentTitle.setTag(item);
                            holder.messageBubble.tag = item;

                        }
                        break;
                    }
                    default:
                    case PROGRAM:
                    case PICTURE:
                    case LINK:{
                            MessageAppViewHolder holder = (MessageAppViewHolder) viewHolder;
                            messageBubble = holder.messageBubble;
                            contentComponent = holder.contentPanel;
                        holder.contentPanel.setTag(item);
                        holder.messageBubble.tag = item;
                        break;
                    }

                }
                break;
            }
            case MSGTYPE_VERIFYMSG:
            case MSGTYPE_SHARECARD:{
                MessageAppViewHolder holder = (MessageAppViewHolder) viewHolder;
                messageBubble = holder.messageBubble;
                contentComponent = holder.contentPanel;
                holder.contentPanel.setTag(item);
                holder.messageBubble.tag = item;
                break;
            }
        }

        JComponent finalContentComponent = contentComponent;
        RCMessageBubble finalMessageBubble = messageBubble;
        if (contentComponent!=null) {
            contentComponent.addMouseListener(new MessageMouseListener() {
                @Override
                public void mouseExited(MouseEvent e) {
                    if (finalMessageBubble != null) {
                        if (e.getX() > finalContentComponent.getWidth() || e.getY() > finalContentComponent.getHeight()) {
                            finalMessageBubble.setBackgroundIcon(finalMessageBubble.getBackgroundNormalIcon());
                        }
                    }
                    super.mouseExited(e);
                }

                @Override
                public void mouseEntered(MouseEvent e) {
                    if (finalMessageBubble != null) {
                        finalMessageBubble.setBackgroundIcon(finalMessageBubble.getBackgroundActiveIcon());
                    }
                    super.mouseEntered(e);
                }

                @Override
                public void mouseReleased(MouseEvent e) {
                    if (e.getButton() == MouseEvent.BUTTON3) {
                        popupMenu.show((Component) e.getSource(), e.getX(), e.getY(), item);
                    }

                    super.mouseReleased(e);
                }
            });
        }

        if (finalMessageBubble!=null) {
            finalMessageBubble.addMouseListener(new MessageMouseListener() {

                @Override
                public void mouseExited(MouseEvent e) {

                          //  if (e.getX() > finalContentComponent.getWidth() || e.getY() > finalContentComponent.getHeight()) {
                                finalMessageBubble.setBackgroundIcon(finalMessageBubble.getBackgroundNormalIcon());
                         //   }


                    super.mouseExited(e);
                }

                @Override
                public void mouseEntered(MouseEvent e) {

                    finalMessageBubble.setBackgroundIcon(finalMessageBubble.getBackgroundActiveIcon());

                    super.mouseEntered(e);
                }


                @Override
                public void mouseReleased(MouseEvent e) {
                    if (e.getButton() == MouseEvent.BUTTON3) {
                        popupMenu.show((Component) e.getSource(), e.getX(), e.getY(), item);
                    }
                }
            });
        }
    }


}
