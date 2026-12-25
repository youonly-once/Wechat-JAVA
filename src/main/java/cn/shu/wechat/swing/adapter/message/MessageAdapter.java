package cn.shu.wechat.swing.adapter.message;

import cn.shu.wechat.api.ContactsTools;
import cn.shu.wechat.constant.DownloadStatus;
import cn.shu.wechat.constant.DownloadType;
import cn.shu.wechat.core.Core;
import cn.shu.wechat.dto.request.msg.url.WXMsgUrl;
import cn.shu.wechat.dto.response.sync.AddMsgList;
import cn.shu.wechat.entity.Contacts;
import cn.shu.wechat.entity.Message;
import cn.shu.wechat.entity.subtype.*;
import cn.shu.wechat.entity.subtype.app.AppMessage;
import cn.shu.wechat.entity.subtype.app.FileOfAppMessage;
import cn.shu.wechat.entity.subtype.app.LinkOfAppMessage;
import cn.shu.wechat.entity.subtype.app.ProgramOfAppMessage;
import cn.shu.wechat.mapper.MessageMapper;
import cn.shu.wechat.service.VoiceAsrService;
import cn.shu.wechat.swing.adapter.BaseAdapter;
import cn.shu.wechat.swing.ImageViewer.ImageGroupSource;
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
import cn.shu.wechat.swing.components.UserInfoPopup;
import cn.shu.wechat.swing.components.message.MessagePopupMenu;
import cn.shu.wechat.swing.components.message.RCAttachmentMessageBubble;
import cn.shu.wechat.swing.frames.ImageViewerFrame;
import cn.shu.wechat.swing.frames.MainFrame;
import cn.shu.wechat.swing.helper.AttachmentIconHelper;
import cn.shu.wechat.swing.helper.MessageViewHolderCacheHelper;
import cn.shu.wechat.swing.media.HeadLoadingSwingWorker;
import cn.shu.wechat.swing.panels.chat.SendMsgListener;
import cn.shu.wechat.task.DownloadManager;
import cn.shu.wechat.task.DownloadTask;
import cn.shu.wechat.utils.*;
import lombok.Setter;
import lombok.extern.log4j.Log4j2;
import org.apache.commons.lang3.StringUtils;
import org.apache.commons.text.StringEscapeUtils;

import javax.imageio.ImageIO;
import javax.swing.*;
import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.event.MouseListener;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import java.net.MalformedURLException;
import java.net.URI;
import java.net.URISyntaxException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;
import java.util.function.Consumer;

/**
 * Created by 舒新胜 on 17-6-2.
 */
@Log4j2
public class MessageAdapter extends BaseAdapter<BaseMessageViewHolder> {
    private final List<Message> messageItems;
    /**
     * 当前会话 id，图片查看器据此向前加载历史图片
     */
    private final String roomId;
    private final MessagePopupMenu popupMenu = new MessagePopupMenu();

    @Setter
    private SendMsgListener sendMsgListener;
    private final MessageViewHolderCacheHelper messageViewHolderCacheHelper = MessageViewHolderCacheHelper.getMessageViewHolderCacheHelper();

    /**
     * 构造消息列表适配器
     *
     * @param messageItems 消息列表数据源，ViewHolder 按该列表下标创建与绑定
     * @param roomId       当前会话 id
     */
    public MessageAdapter(List<Message> messageItems, String roomId) {
        this.messageItems = messageItems;
        this.roomId = roomId;
    }



    /**
     * 获取指定位置消息的一级视图类型，即微信消息类型码
     *
     * @param position 消息在列表中的下标
     * @return 消息类型码
     */
    @Override
    public int getItemViewType(int position) {
        return messageItems.get(position).getMsgType();
    }

    /**
     * 获取指定位置消息的二级视图类型：APP 消息返回 appMsgType，其余类型返回 0
     *
     * @param position 消息在列表中的下标
     * @return APP 消息的 appMsgType，非 APP 消息返回 0
     */
    @Override
    public int getItemSubViewType(int position) {
        Message message = messageItems.get(position);
        if (message instanceof AppMessage appMessage) {
            return appMessage.getAppMsgType();
        }else {
            return 0;
        }
    }

    /**
     * 创建（或从缓存复用）指定位置消息对应的 ViewHolder。
     * 通过模式匹配 switch 按消息具体类型 + 是否自己发送（isSelf）选择左右布局的 ViewHolder，
     * 未匹配到的未知类型沿用默认分支，按文本消息展示。
     *
     * @param viewType    一级视图类型，即消息类型码
     * @param subViewType 二级视图类型，即 APP 消息的 appMsgType
     * @param position    消息在列表中的下标
     * @return 与消息类型及左右布局相匹配的 ViewHolder
     */
    @Override
    public BaseMessageViewHolder onCreateViewHolder(int viewType,int subViewType, int position) {
        Message messageItem = messageItems.get(position);
        boolean isSelf = Core.getUserName().equals(messageItem.getFromUsername());
        boolean isGroup = ContactsTools.isRoomContact(messageItem.getFromUsername());
        messageItem.setGroup(isGroup);

        return switch (messageItem) {
            // 地图
            case MapMessage message when isSelf -> messageViewHolderCacheHelper.tryGetRightMapViewHolder(message);
            case MapMessage message when !isSelf -> messageViewHolderCacheHelper.tryGetLeftMapViewHolder(message);

            // 名片分享、好友申请
            case ContactsCardMessage message when isSelf -> new MessageRightContactsCardOfAppViewHolder();
            case ContactsCardMessage message when !isSelf ->
                    new MessageLeftContactsCardOfAppViewHolder(message.isGroup());

            // 系统消息、撤回消息
            case RecalledMessage ignored1 -> messageViewHolderCacheHelper.tryGetSystemMessageViewHolder();
            case SystemMessage ignored1 -> messageViewHolderCacheHelper.tryGetSystemMessageViewHolder();

            // 文本
            case TextMessage message when isSelf -> messageViewHolderCacheHelper.tryGetRightTextViewHolder();
            case TextMessage message when !isSelf -> messageViewHolderCacheHelper.tryGetLeftTextViewHolder(message);

            // 图片、表情（EmoticonMessage 继承 ImageMessage）
            case ImageMessage message when isSelf -> messageViewHolderCacheHelper.tryGetRightImageViewHolder(message);
            case ImageMessage message when !isSelf -> messageViewHolderCacheHelper.tryGetLeftImageViewHolder(message);

            // 视频、小视频
            case VideoMessage message when isSelf -> messageViewHolderCacheHelper.tryGetRightVideoViewHolder(message);
            case VideoMessage message when !isSelf -> messageViewHolderCacheHelper.tryGetLeftVideoViewHolder(message);

            // 语音
            case VoiceMessage message when isSelf -> messageViewHolderCacheHelper.tryGetRightVoiceViewHolder();
            case VoiceMessage message when !isSelf -> messageViewHolderCacheHelper.tryGetLeftVoiceViewHolder(message);

            // APP 消息-文件
            case FileOfAppMessage message when isSelf -> messageViewHolderCacheHelper.tryGetRightAttachmentViewHolder();
            case FileOfAppMessage message when !isSelf ->
                    messageViewHolderCacheHelper.tryGetLeftAttachmentViewHolder(message);

            // APP 消息-链接、音乐、转账（MusicOfAppMessage、TransferOfAppMessage 继承 LinkOfAppMessage）
            case LinkOfAppMessage message when isSelf -> new MessageRightLinkOfAppViewHolder();
            case LinkOfAppMessage message when !isSelf -> new MessageLeftLinkOfAppViewHolder(message.isGroup());

            // APP 消息-小程序、图片等其余类型
            case AppMessage message when isSelf ->
                    messageViewHolderCacheHelper.tryGetRightProgramOfAppViewHolder(message);
            case AppMessage message when !isSelf ->
                    messageViewHolderCacheHelper.tryGetLeftProgramOfAppViewHolder(message);

            // 其余未知类型沿用原默认分支：按文本消息展示
            default -> isSelf
                    ? messageViewHolderCacheHelper.tryGetRightTextViewHolder()
                    : messageViewHolderCacheHelper.tryGetLeftTextViewHolder(messageItem);
        };
    }

    /**
     * 把指定位置的消息数据绑定到 ViewHolder 上。
     * 先统一处理时间与发送者头像，再按 ViewHolder 类型 switch 分发到各消息类型的绑定方法。
     *
     * @param viewHolder 待绑定的 ViewHolder
     * @param position   消息在列表中的下标
     */
    @Override
    public void onBindViewHolder(BaseMessageViewHolder viewHolder, int position) {
        final Message item = messageItems.get(position);
        Message preItem = position == 0 ? null : messageItems.get(position - 1);

        processTimeAndAvatar(item, preItem, viewHolder);
        viewHolder.revoke.setVisible(item.isRevoke());

        // 分支顺序与 onCreateViewHolder 的类型分发保持一致，便于对照
        switch (viewHolder) {
            // 系统消息、撤回消息
            case MessageSystemMessageViewHolder messageSystemMessageViewHolder
                    when item instanceof SystemMessage systemMessage ->
                    processSystemMessage(messageSystemMessageViewHolder, systemMessage);

            // 名片分享、好友申请（左右差异由 processContactsCardMessage 内部按 ViewHolder 类型分发）
            case MessageContactsCardOfAppViewHolder messageContactsCardOfAppViewHolder
                    when item instanceof ContactsCardMessage contactsCardMessage ->
                    processContactsCardMessage(messageContactsCardOfAppViewHolder, contactsCardMessage);

            // 地图（左右差异由 processMapMessage 内部按 ViewHolder 类型分发）
            case MessageMapViewHolder messageMapViewHolder when item instanceof MapMessage mapMessage ->
                    processMapMessage(messageMapViewHolder, mapMessage);

            // 文本
            case MessageRightTextViewHolder messageRightTextViewHolder when item instanceof TextMessage textMessage ->
                    processRightTextMessage(messageRightTextViewHolder, textMessage);
            case MessageLeftTextViewHolder messageLeftTextViewHolder when item instanceof TextMessage textMessage ->
                    processLeftTextMessage(messageLeftTextViewHolder, textMessage);

            // 图片、表情（左右差异由 processImageMessage 内部按 ViewHolder 类型分发）
            case MessageRightImageViewHolder messageRightImageViewHolder when item instanceof ImageMessage imageMessage ->
                    processImageMessage(messageRightImageViewHolder, imageMessage);
            case MessageLeftImageViewHolder messageLeftImageViewHolder when item instanceof ImageMessage imageMessage ->
                    processImageMessage(messageLeftImageViewHolder, imageMessage);

            // 视频、小视频（左右差异由 processVideoMessage 内部按 ViewHolder 类型分发）
            case MessageVideoViewHolder messageVideoViewHolder when item instanceof VideoMessage videoMessage ->
                    processVideoMessage(messageVideoViewHolder, videoMessage);

            // 语音（左右差异由 processVoiceMessage 内部按 ViewHolder 类型分发）
            case MessageVoiceViewHolder messageVoiceViewHolder when item instanceof VoiceMessage voiceMessage ->
                    processVoice(voiceMessage, messageVoiceViewHolder);

            // APP 消息-文件
            case MessageRightAttachmentViewHolder messageRightAttachmentViewHolder when item instanceof FileOfAppMessage fileMessage ->
                    processRightAttachmentMessage(messageRightAttachmentViewHolder, fileMessage);
            case MessageLeftAttachmentViewHolder messageLeftAttachmentViewHolder when item instanceof FileOfAppMessage fileMessage ->
                    processLeftAttachmentMessage(messageLeftAttachmentViewHolder, fileMessage);

            // APP 消息-链接、音乐、转账（左右差异由 processLinkMessage 内部按 ViewHolder 类型分发）
            case MessageLinkOfAppViewHolder messageLinkOfAppViewHolder when item instanceof LinkOfAppMessage linkMessage ->
                    processLinkMessage(messageLinkOfAppViewHolder, linkMessage);

            // APP 消息-小程序、图片等其余类型（左右差异由 processProgramOfAppMessage 内部按 ViewHolder 类型分发）
            case MessageProgramOfAppViewHolder messageProgramOfAppViewHolder when item instanceof ProgramOfAppMessage appMessage ->
                    processProgramOfAppMessage(messageProgramOfAppViewHolder, appMessage);

            default -> log.warn("未匹配到绑定逻辑, holder={}, msgType={},subMsgType={}",
                    viewHolder.getClass().getSimpleName(), item.getMsgType(),getItemSubViewType(position));
        }
    }

    /**
     * 对方发送的地图消息特有处理：左侧需要显示群聊发送人
     *
     * @param viewHolder 左侧地图消息 ViewHolder
     * @param item       地图消息
     */
    private void processLeftMapMessage(MessageLeftMapViewHolder viewHolder, MapMessage item) {
        // 群聊时左侧显示发送人
        viewHolder.sender.setText(item.getPlainName());
    }

    /**
     * 我发送的地图消息特有处理：右侧无特有逻辑
     *
     * @param viewHolder 右侧地图消息 ViewHolder
     * @param item       地图消息
     */
    private void processRightMapMessage(MessageRightMapViewHolder viewHolder, MapMessage item) {
        // 右侧无特有处理
    }

    /**
     * 地图消息绑定：先做左右差异化处理，再渲染公共内容
     *
     * @param viewHolder 地图消息 ViewHolder（左/右具体类型）
     * @param item       地图消息
     */
    private void processMapMessage(MessageMapViewHolder viewHolder, MapMessage item) {
        switch (viewHolder) {
            case MessageLeftMapViewHolder leftViewHolder -> processLeftMapMessage(leftViewHolder, item);
            case MessageRightMapViewHolder rightViewHolder -> processRightMapMessage(rightViewHolder, item);
            default -> log.warn("未匹配到地图消息 ViewHolder: {}", viewHolder.getClass().getSimpleName());
        }

        viewHolder.title.setText(item.getTitle());
        viewHolder.imageLabel.setIcon(IconUtil.getIcon(this, "/image/image_loading.gif"));
        viewHolder.desc.setText(item.getDesc());

        loadMessageImage(item,viewHolder);


        // 绑定右键菜单
        attachPopupMenu(viewHolder.messageBubble, item, StringUtils.isNotEmpty(item.getUrl()) ? (e -> browseUrl(item.getUrl())) : null);

    }

    /**
     * 消息图片加载入口：
     * 1. 优先加载缩略图 slavePath
     * 2. 缩略图失败，加载全图 filePath
     * 3. 全图失败，用 thumbUrl 下载缩略图到 slavePath 再显示
     *
     * @param item       地图消息
     * @param viewHolder 地图消息 ViewHolder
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
     *
     * @param item       地图消息
     * @param viewHolder 地图消息 ViewHolder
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
     *
     * @param item       地图消息
     * @param viewHolder 地图消息 ViewHolder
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

                DownloadTask<AddMsgList> downloadTask = new DownloadTask<>(item, null);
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

    /**
     * 对方发送的小程序消息特有处理：左侧需要显示群聊发送人
     *
     * @param viewHolder 左侧小程序消息 ViewHolder
     * @param item       APP 消息
     */
    private void processLeftProgramOfAppMessage(MessageLeftProgramOfAppViewHolder viewHolder, AppMessage item) {
        // 群聊时左侧显示发送人
        viewHolder.sender.setText(item.getPlainName());
    }

    /**
     * 我发送的小程序消息特有处理：右侧无特有逻辑
     *
     * @param viewHolder 右侧小程序消息 ViewHolder
     * @param item       APP 消息
     */
    private void processRightProgramOfAppMessage(MessageRightProgramOfAppViewHolder viewHolder, AppMessage item) {
        // 右侧无特有处理
    }

    /**
     * 小程序消息绑定：先做左右差异化处理，再渲染公共内容
     *
     * @param viewHolder 小程序消息 ViewHolder（左/右具体类型）
     * @param item       APP 消息
     */
    private void processProgramOfAppMessage(MessageProgramOfAppViewHolder viewHolder, AppMessage item) {
        switch (viewHolder) {
            case MessageLeftProgramOfAppViewHolder leftViewHolder ->
                    processLeftProgramOfAppMessage(leftViewHolder, item);
            case MessageRightProgramOfAppViewHolder rightViewHolder ->
                    processRightProgramOfAppMessage(rightViewHolder, item);
            default -> log.warn("未匹配到小程序消息 ViewHolder: {}", viewHolder.getClass().getSimpleName());
        }

        viewHolder.title.setText(item.getTitle());
        viewHolder.sourceName.setText(item.getSourceName());
        if (StringUtils.isNotEmpty(item.getSourceIconUrl())){
            ExecutorServiceUtil.getGlobalExecutorService().submit(() -> {
                try {
                    ImageIcon imageIcon = new ImageIcon(URI.create(item.getSourceIconUrl()).toURL());
                    IconUtil.preferredImageSize(imageIcon, 16, 16);
                    SwingUtilities.invokeLater(() -> {viewHolder.sourceIcon.setIcon(imageIcon);viewHolder.sourceIcon.repaint(); });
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
                downloadTask.setMsg(item);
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


        // 左键打开链接；悬停高亮与右键菜单由同一个监听器负责
        attachPopupMenu(viewHolder.messageBubble, item,
                StringUtils.isNotEmpty(item.getUrl()) ? e -> browseUrl(item.getUrl()) : null);

    }

    /**
     * 把下载得到的图片字节渲染到小程序消息的图片区域：
     * GIF 保持原尺寸比例缩放，普通图片按最大宽高等比缩放
     *
     * @param item          APP 消息
     * @param appViewHolder 小程序消息 ViewHolder
     * @param secondBytes   图片字节内容，为 null 时直接返回
     */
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
     * @param holder 系统消息、撤回消息的 ViewHolder
     * @param item   系统消息
     */
    private void processSystemMessage(MessageSystemMessageViewHolder holder, SystemMessage item) {
        holder.text.setText(HtmlTextUtil.toDisplayText(item.getPlaintext()));
    }

    /**
     * 其它用户的附件消息
     *
     * @param holder 左侧附件消息 ViewHolder
     * @param item   文件类 APP 消息
     */
    private void processLeftAttachmentMessage(MessageLeftAttachmentViewHolder holder, FileOfAppMessage item) {


        updateFileDownloadProgress(holder, item);

        // 左键打开文件；悬停高亮与右键菜单由同一个监听器负责
        attachPopupMenu(holder.messageBubble, item, e -> FileUtil.openFileWithDefaultApplication(item.getFilePath()));
    }

    /**
     * 自己发送的附件消息
     *
     * @param holder 右侧附件消息 ViewHolder
     * @param item   文件类 APP 消息
     */
    private void processRightAttachmentMessage(MessageRightAttachmentViewHolder holder, FileOfAppMessage item) {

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
                    sendMsgListener.sendFileMessage(item.getFilePath());

                    super.mouseClicked(e);
                }
            });
        }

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

        // 左键打开文件；悬停高亮与右键菜单由同一个监听器负责
        attachPopupMenu(holder.messageBubble, item, e -> FileUtil.openFileWithDefaultApplication(item.getFilePath()));

    }

    /**
     * 更新下载文件进度
     *
     * @param holder 附件消息 ViewHolder（左/右）
     * @param item   文件类 APP 消息
     */
    private void updateFileDownloadProgress(MessageAttachmentViewHolder holder, FileOfAppMessage item) {
        String fileSizeString = FileUtil.fileSizeString(item.getFileSize());
        holder.sizeLabel.setText("0/" + fileSizeString);
        String filePath = item.getFilePath();

        ImageIcon attachmentTypeIcon = AttachmentIconHelper.getImageIcon(filePath);
        holder.attachmentIcon.setIcon(attachmentTypeIcon);
        holder.attachmentTitle.setText(item.getFileName());

        if (DownloadManager.containsTask(item.getFilePath())) {
            if (DownloadManager.getStatus(item.getFilePath()) == DownloadStatus.FAIL) {
                holder.progressBar.setVisible(false);
                holder.sizeLabel.setText("下载失败");
                return;
            } else if (DownloadManager.getStatus(item.getFilePath()) == DownloadStatus.SUCCESS){
                holder.progressBar.setValue(100);
                holder.progressBar.setVisible(false);
                holder.sizeLabel.setText(fileSizeString);
                return;
            }
        }else{
             holder.sizeLabel.setText(fileSizeString);
             return;
        }

        holder.progressBar.setValue(1);
        holder.progressBar.setVisible(true);
        holder.sizeLabel.setText("0/" + fileSizeString);

        BlockingQueue<Long> progress = DownloadManager.getProcessLinkedBlockingDeque(item.getFilePath());
        if (progress == null) {return;}
        new SwingWorker<Object, Long>() {
            long p;
            @Override
            protected Object doInBackground() throws Exception {
                //已下载字节数
                List<Long> batch = new ArrayList<>(50);
                while (true) {
                    batch.clear();
                    // 先阻塞式获取一个，确保有数据
                    batch.add(progress.take());
                    // 总共最多获取10个
                    progress.drainTo(batch, 49);
                    p = batch.getLast();
                    //完成
                    if (p == -2) { break;}
                    //失败
                    if (p == -1) {break;}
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
                holder.sizeLabel.setText(FileUtil.fileSizeString(loadedSize)+"/"+fileSizeString);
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
                    holder.sizeLabel.setText(fileSizeString);
                }
                holder.revalidate();
                holder.repaint();

            }
        }.execute();
    }

    /**
     * 图片消息绑定：公共渲染 + 左右差异化处理 + 右键菜单
     * <p>
     * 左右图片 ViewHolder 没有共同的基类（都直接继承 BaseMessageViewHolder），
     * 因此按具体类型分别取 image 组件渲染。
     *
     * @param viewHolder 图片消息 ViewHolder（左/右具体类型）
     * @param item       图片消息（含表情消息）
     */
    private void processImageMessage(BaseMessageViewHolder viewHolder, ImageMessage item) {

        final JLabel imageLabel = switch (viewHolder) {
            case MessageLeftImageViewHolder leftViewHolder -> leftViewHolder.image;
            case MessageRightImageViewHolder rightViewHolder -> rightViewHolder.image;
            default -> new JLabel();
        };
        //显示加载中
        ImageIcon imageIcon = IconUtil.getIcon(this, "/image/image_loading.gif");
        imageLabel.setIcon(imageIcon);
        String filePath = item.getSlavePath();
        if (StringUtils.isEmpty(filePath)) {
            filePath = item.getFilePath();
        }
        final String finalPath = filePath;

        ExecutorServiceUtil.getGlobalExecutorService().submit(new Runnable() {
            @Override
            public void run() {
                //阻塞
                DownloadManager.awaitDownload(finalPath, 1000 * 60 * 2);
                File file = new File(finalPath);

                ImageIcon imageIcon = null;
                if (file.length() > 0) {

                    if (item.getImgHeight() == 0 || item.getImgWidth() == 0) {
                        imageIcon = IconUtil.getIconFromFile(file);
                        item.setImgWidth(imageIcon.getIconWidth());
                        item.setImgHeight(imageIcon.getIconHeight());
                    }

                    if (IconUtil.isGIFByFile(finalPath)) {
                        imageIcon = IconUtil.preferredGifSize(finalPath, item.getImgWidth(), item.getImgHeight(), MessageRightImageViewHolder.maxWidth, MessageRightImageViewHolder.maxHeight);
                    } else {
                        if (imageIcon == null) {
                            imageIcon = IconUtil.getIconFromFile(file);
                        }
                        IconUtil.preferredImageSize(imageIcon, MessageRightImageViewHolder.maxWidth, MessageRightImageViewHolder.maxHeight);
                    }
                }
                ImageIcon finalImageIcon = imageIcon;
                SwingUtilities.invokeLater(() -> {
                    if (finalImageIcon == null) {
                        imageLabel.setIcon(null);
                        imageLabel.setText("[不支持的表情消息，请在手机上查看]");
                    }else{
                        imageLabel.setPreferredSize(new Dimension(finalImageIcon.getIconWidth(), finalImageIcon.getIconHeight()));
                        imageLabel.setIcon(finalImageIcon);
                    }
                    repaintAfterValidate(viewHolder);
                });

            }

            ;

        });

        switch (viewHolder) {
            case MessageLeftImageViewHolder ignored -> {

            }
            case MessageRightImageViewHolder rightViewHolder -> processRightImageMessage(rightViewHolder, item);
            default -> log.warn("未匹配到图片消息 ViewHolder: {}", viewHolder.getClass().getSimpleName());
        }

        // 绑定右键菜单
        attachPopupMenu(imageLabel, item, e -> {
            File file = new File(item.getFilePath());
            if (!file.exists() && file.length()==0) {
                return;
            }
            if (IconUtil.isGIFByFile(item.getFilePath())) {
                FileUtil.openFileWithDefaultApplication(item.getFilePath());
            } else {
                //小图片 用自带图片查看器，按消息顺序支持左右翻页
                ImageViewerFrame.topShow(ImageGroupSource.fromChat(roomId, messageItems, item));
            }
        });
    }

    /**
     * 处理 对方 发送的语音消息：已转写的语音去掉未读点
     *
     * @param holder 左侧语音消息 ViewHolder
     * @param item   语音消息
     */
    private void processLeftVoiceMessage(MessageLeftVoiceViewHolder holder, VoiceMessage item) {
        if (StringUtils.isNotEmpty(item.getVoiceText())){
            holder.removeUnreadPoint();
        }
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
     * 处理语音消息：先渲染公共内容，再做左右差异化处理，最后挂右键菜单
     *
     * @param item   语音消息
     * @param holder 语音消息 ViewHolder（左/右具体类型）
     */
    private void processVoice(VoiceMessage item, MessageVoiceViewHolder holder) {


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
        holder.voicePath = item.getFilePath();
        holder.voiceLength = Math.toIntExact(item.getVoiceLength());

        // 右键菜单“转文字”处理
        this.popupMenu.setAsrHandler(this::handleAsrMenuAction);

        // 左右差异化处理
        switch (holder) {
            case MessageLeftVoiceViewHolder leftViewHolder -> processLeftVoiceMessage(leftViewHolder, item);
            case MessageRightVoiceViewHolder rightViewHolder -> {
            }
            default -> log.warn("未匹配到语音消息 ViewHolder: {}", holder.getClass().getSimpleName());
        }

        // 绑定右键菜单
        attachPopupMenu(holder.messageBubble, item, e -> holder.play());
    }

    /**
     * 刷新 ViewHolder 布局以适应动态显示/隐藏的组件
     *
     * @param holder 需要刷新的 ViewHolder
     */
    private void refreshHolderLayout(BaseMessageViewHolder holder) {
        holder.revalidate();
        holder.repaint();
        Container parent = holder.getParent();
        if (parent != null) {
            parent.revalidate();
            parent.repaint();
        }
    }

    /**
     * 重验后延后一拍再重绘：revalidate 校验完成前组件 bounds 仍是旧值，
     * 立即 repaint 的脏区域按旧尺寸计算，尺寸变大的图标会出现空白或残缺，
     * 只能靠滚动等全量重绘恢复；延后到校验完成后按新 bounds 重绘可消除该问题
     *
     * @param holder 图标发生变化的组件
     */
    private void repaintAfterValidate(JComponent holder) {
        holder.revalidate();
        SwingUtilities.invokeLater(() -> {
            Container parent = holder.getParent();
            if (parent != null) {
                parent.repaint();
            }
            holder.repaint();
        });
    }

    /**
     * 将语音转文字结果存入数据库的 voice_text 字段
     *
     * @param item 语音消息
     * @param text 识别出的文字内容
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
     * 我发送的视频：重发按钮
     *
     * @param holder 右侧视频消息 ViewHolder
     * @param item   视频消息
     */
    private void processRightVideoMessage(MessageRightVideoViewHolder holder, VideoMessage item) {
        // 判断是否显示重发按钮
        holder.resend.setVisible(item.isNeedToResend());
        if (holder.resend.getMouseListeners().length<=1) {
            holder.resend.addMouseListener(new MessageMouseListener() {
                @Override
                public void mouseClicked(MouseEvent e) {
                    ChatUtil.deleteMessage(item);
                    sendMsgListener.sendFileMessage(item.getFilePath());

                    super.mouseClicked(e);
                }
            });
        }
    }

    /**
     * 视频消息绑定：先渲染公共内容，再做左右差异化处理，最后挂右键菜单
     *
     * @param holder 视频消息 ViewHolder（左/右具体类型）
     * @param item   视频消息
     */
    private void processVideoMessage(MessageVideoViewHolder holder, VideoMessage item) {
        //#############判断缩略图是否下载完成#########################

        holder.slaveImgLabel.setIcon(IconUtil.getIcon(this, "/image/image_loading.gif"));
        if (!DownloadManager.containsTask(item.getSlavePath())) {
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
                DownloadManager.awaitDownload(slaveImgPath, 1000 * 60 * 2);
                holder.timeLabel.setText(MediaUtil.getSecString(item.getPlayLength()));
                File file = new File(slaveImgPath);
                if (!file.exists()) {
                    return;
                }
                try {
                    Image scaledImageByHeight = IconUtil.getScaledImageByMax(ImageIO.read(file), MessageRightVideoViewHolder.maxWidth, MessageRightVideoViewHolder.maxHeight);
                    ImageIcon imageIcon = new ImageIcon(scaledImageByHeight);
                    IconUtil.preferredImageSize(imageIcon, MessageRightVideoViewHolder.maxWidth, MessageRightVideoViewHolder.maxHeight);
                    SwingUtilities.invokeLater(() -> {
                        holder.slaveImgLabel.setIcon(imageIcon);
                        repaintAfterValidate(holder);
                    });
                } catch (IOException e) {
                    log.error(e.getMessage(), e);
                }


                //缩放后的图像宽高
                Dimension scaleDimension = IconUtil.getScaleDimension(item.getImgWidth()
                        , item.getImgHeight(), MessageRightVideoViewHolder.maxWidth, MessageRightVideoViewHolder.maxHeight);
                //播放按钮不能高于图像宽高
                ImageIcon playImg = IconUtil.getIcon(this, "/image/play48.png");
                IconUtil.preferredImageSize(playImg, scaleDimension.width - 10, scaleDimension.height - 10);

                SwingUtilities.invokeLater(() -> {
                    holder.playImgLabel.setIcon(playImg);
                    repaintAfterValidate(holder);
                });


            }
        });


        // 左右差异化处理
        switch (holder) {
            case MessageLeftVideoViewHolder leftViewHolder -> {
            }
            case MessageRightVideoViewHolder rightViewHolder -> processRightVideoMessage(rightViewHolder, item);
            default -> log.warn("未匹配到视频消息 ViewHolder: {}", holder.getClass().getSimpleName());
        }

        // 左键打开视频；悬停高亮与右键菜单由同一个监听器负责
        attachPopupMenu(holder.contentLayeredPane, item, e -> openVideo(item));
    }

    /**
     * 我发送的图片：发送进度、重发按钮
     *
     * @param holder 右侧图片消息 ViewHolder
     * @param item   图片消息
     */
    private void processRightImageMessage(MessageRightImageViewHolder holder, ImageMessage item) {
        holder.sendingProgress.setVisible(item.getProgress() != 100);

        // 判断是否显示重发按钮
        holder.resend.setVisible(item.isNeedToResend());
        if (holder.resend.getMouseListeners().length <= 1) {
            holder.resend.addMouseListener(new MessageMouseListener() {
                @Override
                public void mouseClicked(MouseEvent e) {
                    ChatUtil.deleteMessage(item);
                    sendMsgListener.sendFileMessage(item.getFilePath());

                    super.mouseClicked(e);
                }
            });
        }
    }

    /**
     * 处理 我发送的文本消息
     *
     * @param holder 右侧文本消息 ViewHolder
     * @param item   文本消息
     */
    private void processRightTextMessage(MessageRightTextViewHolder holder, final TextMessage item) {

        holder.text.setText(item.getPlaintext());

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
                    sendMsgListener.sendTextMessage(item.getContent());
                    super.mouseClicked(e);
                }
            });
        }


        // 绑定右键菜单
        attachPopupMenu(holder.messageBubble, item, null);

    }

    /**
     * 处理 对方 发送的文本消息
     *
     * @param holder 左侧文本消息 ViewHolder
     * @param item   文本消息
     */
    private void processLeftTextMessage(MessageLeftTextViewHolder holder, final TextMessage item) {


        holder.text.setText(item.getPlaintext() == null ? "[空消息]" : item.getPlaintext());

        attachPopupMenu(holder.messageBubble, item, null);
    }

    /**
     * 名片消息绑定：左右无差异，直接渲染公共内容
     *
     * @param cardOfAppViewHolder 名片消息 ViewHolder
     * @param item                名片（联系人卡片）消息
     */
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
                downloadTask.setMsg(item);
                downloadTask.setResourceType(WXMsgUrl.SLAVE_TYPE);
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

        attachPopupMenu(cardOfAppViewHolder.messageBubble, item, e -> {
            UserInfoPopup instance = UserInfoPopup.getInstance();
            instance.setContacts(contacts);
            instance.show(e.getComponent(), e.getX(), e.getY());
        });
    }

    /**
     * 链接消息绑定：左右无差异，直接渲染公共内容
     *
     * @param linkViewHolder 链接类 APP 消息 ViewHolder
     * @param item           链接类 APP 消息（链接、音乐、转账）
     */
    private void processLinkMessage(MessageLinkOfAppViewHolder linkViewHolder, LinkOfAppMessage item) {
        linkViewHolder.title.setText(item.getTitle());
        if (StringUtils.isNotEmpty(item.getDesc()) && !Objects.equals(item.getTitle(),item.getDesc())){
            linkViewHolder.desc.setText(ellipsisText(linkViewHolder.desc, StringEscapeUtils.unescapeHtml4(item.getDesc())));
        }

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
                    downloadTask.setMsg(item);
                    downloadTask.setResourceType(WXMsgUrl.SLAVE_TYPE);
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


        // 绑定右键菜单
        attachPopupMenu(linkViewHolder.messageBubble, item, StringUtils.isNotEmpty(item.getUrl()) ? (e -> browseUrl(item.getUrl())) : null);
    }

    /**
     * 按控件列宽截断文本，超出部分以省略号结尾，保证描述只显示一行
     *
     * @param area 显示文本的控件
     * @param text 原始文本
     * @return 截断后的文本
     */
    private static String ellipsisText(JTextArea area, String text) {
        if (StringUtils.isEmpty(text)) {
            return "";
        }
        // 换行和连续空白统一压成单个空格，避免出现多行
        String plainText = text.replaceAll("\\s+", " ").trim();
        FontMetrics metrics = area.getFontMetrics(area.getFont());
        int maxWidth = area.getColumns() * metrics.charWidth('m');
        String ellipsis = "...";
        if (metrics.stringWidth(plainText) <= maxWidth) {
            return plainText;
        }
        int ellipsisWidth = metrics.stringWidth(ellipsis);
        int width = 0;
        int end = 0;
        // 按码点遍历，防止把 emoji 等代理对字符截成半个
        while (end < plainText.length()) {
            int codePoint = plainText.codePointAt(end);
            String current = new String(Character.toChars(codePoint));
            int currentWidth = metrics.stringWidth(current);
            if (width + currentWidth + ellipsisWidth > maxWidth) {
                break;
            }
            width += currentWidth;
            end += Character.charCount(codePoint);
        }
        return plainText.substring(0, end) + ellipsis;
    }

    /**
     * 处理消息发送时间 以及 消息发送者头像
     *
     * @param item    当前消息
     * @param preItem 上一条消息，可能为 null
     * @param holder  当前消息的 ViewHolder
     */
    private void processTimeAndAvatar(Message item, Message preItem, BaseMessageViewHolder holder) {
        LocalDateTime messageTime = item.getMessageTime();
        if (messageTime == null) {
            messageTime = item.getCreateTime();
            item.setMessageTime(messageTime);
        }
        if (ContactsTools.isRoomContact(item.getFromUsername())){
            if (StringUtils.isNotEmpty(item.getPlainName()) && !item.getPlainName().equals(item.getFromMemberOfGroupUsername())) {
                holder.sender.setText(item.getPlainName());
            }else if (StringUtils.isNotEmpty(item.getFromMemberOfGroupDisplayname())){
                holder.sender.setText(item.getFromMemberOfGroupDisplayname());
            } else if (StringUtils.isNotEmpty(item.getFromMemberOfGroupNickname())){
                holder.sender.setText(item.getFromMemberOfGroupNickname());
            }else{
                holder.sender.setText("未识别");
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

        // 时间项支持点击切换：默认相对时间，点击后显示精确到秒的完整时间
        bindTimeToggle(holder.time, messageTime);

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


    /**
     * 时间项点击切换所需的三类客户端属性
     */
    private static final String TIME_FULL_TEXT = "messageTimeFullText";

    private static final String TIME_RELATIVE_TEXT = "messageTimeRelativeText";

    private static final String TIME_TOGGLE_INSTALLED = "messageTimeToggleInstalled";

    /**
     * 让消息时间项可点击：默认显示相对时间，点击后显示精确到秒的完整时间，再次点击恢复。
     * 监听器只装一次，随消息列表复用；每次绑定都刷新记录的时间文本
     *
     * @param timeLabel   时间标签
     * @param messageTime 本条消息的时间
     */
    private void bindTimeToggle(JLabel timeLabel, LocalDateTime messageTime) {
        String fullText = messageTime.format(DateTimeFormatter.ofPattern(DateUtils.YYYY_MM_DD_HH_MM_SS));
        timeLabel.putClientProperty(TIME_FULL_TEXT, fullText);
        timeLabel.putClientProperty(TIME_RELATIVE_TEXT, timeLabel.getText());
        timeLabel.setToolTipText("点击查看精确时间");
        timeLabel.setCursor(new Cursor(Cursor.HAND_CURSOR));
        if (Boolean.TRUE.equals(timeLabel.getClientProperty(TIME_TOGGLE_INSTALLED))) {
            return;
        }
        timeLabel.putClientProperty(TIME_TOGGLE_INSTALLED, Boolean.TRUE);
        timeLabel.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                Object full = timeLabel.getClientProperty(TIME_FULL_TEXT);
                Object relative = timeLabel.getClientProperty(TIME_RELATIVE_TEXT);
                if (full == null || relative == null) {
                    return;
                }
                boolean showingFull = full.equals(timeLabel.getText());
                timeLabel.setText(showingFull ? relative.toString() : full.toString());
            }
        });
    }


    /**
     * 给头像绑定点击事件：点击后按发送人 id 查找到联系人，弹出用户信息浮窗
     *
     * @param avatarLabel 头像标签
     * @param item        当前消息
     * @param senderId    发送人 id（群聊时为群成员 id）
     * @param roomId      会话 id（群聊时为群 id）
     */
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

    /**
     * 获取消息列表的消息条数
     *
     * @return 消息条数
     */
    @Override
    public int getCount() {
        return messageItems.size();
    }


    private void attachPopupMenu(JComponent contentComponent, Message item, Consumer<MouseEvent> leftClickAction) {
        attachPopupMenu(null, contentComponent, item, leftClickAction);
    }

    private void attachPopupMenu(RCAttachmentMessageBubble messageBubble, Message item, Consumer<MouseEvent> leftClickAction) {
        attachPopupMenu(messageBubble, null, item, leftClickAction);
    }

    /**
     * 绑定消息的鼠标交互：悬停高亮、右键菜单、可选的左键行为。
     * <p>
     * 三类事件共用同一个监听器、同一次递归安装，避免「右键装在整棵子树、左键装在父容器」
     * 这种范围不一致导致左键收不到事件的问题。
     *
     * @param item            当前消息
     * @param leftClickAction 左键点击行为，不需要左键行为的消息类型传 null
     */
    private void attachPopupMenu(RCAttachmentMessageBubble messageBubble, JComponent contentComponent, Message item, Consumer<MouseEvent> leftClickAction) {

        if (contentComponent == null && messageBubble == null) {
            return;
        }
        // 重复绑定（如发送成功后的 notifyItemChanged）前先清掉上一次安装的同类监听器，
        // 否则监听器累积会让一次点击触发多次动作

        if (messageBubble != null) {
            removeRecursiveMouseListener(messageBubble, MessageInteractionListener.class);
        } else {
            removeRecursiveMouseListener(contentComponent, MessageInteractionListener.class);
        }

        MessageInteractionListener messageMouseListener = new MessageInteractionListener(item, messageBubble, leftClickAction);

        if (messageBubble != null) {
            installRecursiveMouseListener(messageBubble, messageMouseListener);
        } else {
            installRecursiveMouseListener(contentComponent, messageMouseListener);
        }
    }

    private void installRecursiveMouseListener(Component c, MessageMouseListener listener) {
        c.addMouseListener(listener);
        if (c instanceof Container container) {
            for (Component child : container.getComponents()) {
                installRecursiveMouseListener(child, listener);
            }
        }
    }

    /**
     * 递归移除指定类型的鼠标监听器
     *
     * @param c            起始组件
     * @param listenerType 要移除的监听器类型
     */
    private void removeRecursiveMouseListener(Component c, Class<?> listenerType) {
        for (MouseListener listener : c.getMouseListeners()) {
            if (listenerType.isInstance(listener)) {
                c.removeMouseListener(listener);
            }
        }
        if (c instanceof Container container) {
            for (Component child : container.getComponents()) {
                removeRecursiveMouseListener(child, listenerType);
            }
        }
    }

    /**
     * 左键点击视频：用默认程序打开，文件下载中则给出提示
     *
     * @param item 视频消息
     */
    private void openVideo(VideoMessage item) {
        DownloadStatus status = DownloadManager.getStatus(item.getFilePath());
        if (status == DownloadStatus.RUNNING) {
            JOptionPane.showMessageDialog(MainFrame.getContext(), "下载中...", "文件不存在", JOptionPane.WARNING_MESSAGE);
            return;
        }
        FileUtil.openFileWithDefaultApplication(item.getFilePath());
    }

    /**
     * 左键点击小程序/链接：用系统默认浏览器打开
     *
     * @param url 链接地址
     */
    private void browseUrl(String url) {
        try {
            Desktop.getDesktop().browse(new URI(url));
        } catch (IOException | URISyntaxException e) {
            log.error(e);
        }
    }

    /**
     * 消息的鼠标交互监听器：悬停高亮 + 右键菜单 + 可选左键行为。
     * <p>
     * 用具名类型而非匿名类，是为了重复绑定时能按类型移除上一次的实例，
     * 避免监听器累积导致一次点击触发多次动作。
     */
    private class MessageInteractionListener extends MessageMouseListener {
        private final Message item;
        private final RCAttachmentMessageBubble messageBubble;
        private final Consumer<MouseEvent> leftClickAction;

        private MessageInteractionListener(Message item, RCAttachmentMessageBubble messageBubble,
                                           Consumer<MouseEvent> leftClickAction) {
            this.item = item;
            this.messageBubble = messageBubble;
            this.leftClickAction = leftClickAction;
        }

        @Override
        public void mouseExited(MouseEvent e) {
            if (messageBubble != null) {
                messageBubble.setBackgroundIcon(messageBubble.getBackgroundNormalIcon());
            }
        }

        @Override
        public void mouseEntered(MouseEvent e) {
            if (messageBubble != null) {
                messageBubble.setBackgroundIcon(messageBubble.getBackgroundActiveIcon());
            }
        }

        @Override
        public void mouseReleased(MouseEvent e) {
            if (e.getButton() == MouseEvent.BUTTON3) {
                popupMenu.show((Component) e.getSource(), e.getX(), e.getY(), item);
            } else if (e.getButton() == MouseEvent.BUTTON1 && leftClickAction != null) {
                leftClickAction.accept(e);
            }
        }
    }


}
