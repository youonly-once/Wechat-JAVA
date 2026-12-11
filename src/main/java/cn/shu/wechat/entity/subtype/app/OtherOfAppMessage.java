package cn.shu.wechat.entity.subtype.app;

import cn.shu.wechat.constant.WxRespConstant;
import cn.shu.wechat.dto.response.sync.AddMsgList;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;
import lombok.experimental.SuperBuilder;

/**
 * 链接/公众号文章消息（msgType=49, appMsgType=5）
 */
@EqualsAndHashCode(callSuper = true)
@Data
@SuperBuilder
@NoArgsConstructor
public class OtherOfAppMessage extends AppMessage {
    @Override
    public void prepareIncoming(AddMsgList msg) {
        super.prepareIncoming(msg);
        setFilePath(msg.getFilePath());
        setFileName(msg.getFileName());
        setFileSize(msg.getFileSize());
        msg.setMsgType(WxRespConstant.WXReceiveMsgCodeEnum.MSGTYPE_TEXT.getCode());
        msg.setPlainText(msg.getContent());
        this.setPlaintext(msg.getPlainText());
    }

    @Override
    public void downloadResource() {

    }

}
