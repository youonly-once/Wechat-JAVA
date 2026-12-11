package cn.shu.wechat.entity.subtype.app;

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
public class TransferOfAppMessage extends LinkOfAppMessage {
    @Override
    public void prepareIncoming(AddMsgList msg) {
        super.prepareIncoming(msg);
        setFilePath(msg.getFilePath());
        setFileName(msg.getFileName());
        setFileSize(msg.getFileSize());
        msg.setPlainText(getDesc() == null ? "[微信转账]" : getDesc());
        setPlaintext(msg.getPlainText());
    }

    @Override
    public void downloadResource() {

    }
}
