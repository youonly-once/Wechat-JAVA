package cn.shu.wechat.swing.helper;

import cn.shu.wechat.entity.Message;
import cn.shu.wechat.entity.subtype.app.AppMessage;
import cn.shu.wechat.entity.subtype.ImageMessage;
import cn.shu.wechat.entity.subtype.MapMessage;
import cn.shu.wechat.entity.subtype.VideoMessage;
import cn.shu.wechat.swing.adapter.message.app.attachment.MessageLeftAttachmentViewHolder;
import cn.shu.wechat.swing.adapter.message.app.attachment.MessageRightAttachmentViewHolder;
import cn.shu.wechat.swing.adapter.message.app.program.MessageLeftProgramOfAppViewHolder;
import cn.shu.wechat.swing.adapter.message.app.program.MessageProgramOfAppViewHolder;
import cn.shu.wechat.swing.adapter.message.app.program.MessageRightProgramOfAppViewHolder;
import cn.shu.wechat.swing.adapter.message.image.MessageLeftImageViewHolder;
import cn.shu.wechat.swing.adapter.message.image.MessageRightImageViewHolder;
import cn.shu.wechat.swing.adapter.message.map.MessageLeftMapViewHolder;
import cn.shu.wechat.swing.adapter.message.map.MessageRightMapViewHolder;
import cn.shu.wechat.swing.adapter.message.system.MessageSystemMessageViewHolder;
import cn.shu.wechat.swing.adapter.message.text.MessageLeftTextViewHolder;
import cn.shu.wechat.swing.adapter.message.text.MessageRightTextViewHolder;
import cn.shu.wechat.swing.adapter.message.video.MessageLeftVideoViewHolder;
import cn.shu.wechat.swing.adapter.message.video.MessageRightVideoViewHolder;
import cn.shu.wechat.swing.adapter.message.video.MessageVideoViewHolder;
import cn.shu.wechat.swing.adapter.message.voice.MessageLeftVoiceViewHolder;
import cn.shu.wechat.swing.adapter.message.voice.MessageRightVoiceViewHolder;
import cn.shu.wechat.utils.IconUtil;
import lombok.Getter;


public class MessageViewHolderCacheHelper {
    @Getter
    private static MessageViewHolderCacheHelper messageViewHolderCacheHelper = new MessageViewHolderCacheHelper();
    private MessageViewHolderCacheHelper() {

    }


    public MessageRightTextViewHolder tryGetRightTextViewHolder() {
        return new MessageRightTextViewHolder();

    }

    public MessageRightImageViewHolder tryGetRightImageViewHolder(ImageMessage messageItem) {
        if (messageItem.getImgWidth() == null||messageItem.getImgHeight() == null) {
            return new MessageRightImageViewHolder(null);
        }
        return new MessageRightImageViewHolder(IconUtil.getScaleDimension(messageItem.getImgWidth(),messageItem.getImgHeight()
                ,MessageRightImageViewHolder.maxWidth,MessageRightImageViewHolder.maxHeight));

    }

    public MessageRightAttachmentViewHolder tryGetRightAttachmentViewHolder() {

        return new MessageRightAttachmentViewHolder();

    }

    public MessageLeftTextViewHolder tryGetLeftTextViewHolder(Message messageItem) {

        return new MessageLeftTextViewHolder(messageItem.isGroup());

    }

    public MessageLeftImageViewHolder tryGetLeftImageViewHolder(ImageMessage messageItem) {
        if (messageItem.getImgWidth() == null||messageItem.getImgHeight() == null) {
            return new MessageLeftImageViewHolder(messageItem.isGroup(),null);
        }
        return new MessageLeftImageViewHolder(messageItem.isGroup(),IconUtil.getScaleDimension(messageItem.getImgWidth(),messageItem.getImgHeight()
                ,MessageRightImageViewHolder.maxWidth,MessageRightImageViewHolder.maxHeight));

    }

    public MessageLeftVideoViewHolder tryGetLeftVideoViewHolder(VideoMessage messageItem) {

        return new MessageLeftVideoViewHolder(messageItem.isGroup(),
                IconUtil.getScaleDimension(messageItem.getImgWidth()
                        , messageItem.getImgHeight(), MessageVideoViewHolder.maxWidth,MessageVideoViewHolder.maxHeight));

    }

    public MessageRightVideoViewHolder tryGetRightVideoViewHolder(VideoMessage messageItem) {

        return new MessageRightVideoViewHolder(
                IconUtil.getScaleDimension(messageItem.getImgWidth()
                        , messageItem.getImgHeight(),MessageVideoViewHolder.maxWidth,MessageVideoViewHolder.maxHeight));

    }

    public MessageLeftVoiceViewHolder tryGetLeftVoiceViewHolder(Message messageItem) {

        return new MessageLeftVoiceViewHolder(messageItem.isGroup());

    }

    public MessageRightVoiceViewHolder tryGetRightVoiceViewHolder() {

        return new MessageRightVoiceViewHolder();

    }
    public MessageLeftMapViewHolder tryGetLeftMapViewHolder(MapMessage messageItem) {

        return new MessageLeftMapViewHolder(messageItem.isGroup());

    }

    public MessageRightMapViewHolder tryGetRightMapViewHolder(MapMessage messageItem) {
        return new MessageRightMapViewHolder();

    }
    public MessageLeftProgramOfAppViewHolder tryGetLeftProgramOfAppViewHolder(AppMessage messageItem) {

        return new MessageLeftProgramOfAppViewHolder(messageItem.isGroup(),IconUtil.getScaleDimension(messageItem.getImgWidth(),messageItem.getImgHeight()
                , MessageProgramOfAppViewHolder.maxWidth, MessageProgramOfAppViewHolder.maxHeight),messageItem.getTitle());

    }

    public MessageRightProgramOfAppViewHolder tryGetRightProgramOfAppViewHolder(AppMessage messageItem) {
        return new MessageRightProgramOfAppViewHolder(IconUtil.getScaleDimension(messageItem.getImgWidth(),messageItem.getImgHeight()
                ,MessageProgramOfAppViewHolder.maxWidth,MessageProgramOfAppViewHolder.maxHeight),messageItem.getTitle() );

    }

    public MessageLeftAttachmentViewHolder tryGetLeftAttachmentViewHolder(Message messageItem) {

        return new MessageLeftAttachmentViewHolder(messageItem.isGroup());
    }

    public MessageSystemMessageViewHolder tryGetSystemMessageViewHolder() {
        return new MessageSystemMessageViewHolder();
    }


}
