package cn.shu.wechat.entity.subtype.app;

import cn.shu.wechat.api.DownloadTools;
import cn.shu.wechat.dto.response.sync.AddMsgList;
import lombok.*;
import lombok.experimental.SuperBuilder;

/**
 * 链接/公众号文章消息（msgType=49, appMsgType=5）
 */
@EqualsAndHashCode(callSuper = true)
@Data
@SuperBuilder
@NoArgsConstructor
public class LinkOfAppMessage extends AppMessage {
    @Override
    public void prepareIncoming(AddMsgList msg) {
        super.prepareIncoming(msg);
        setFilePath(msg.getFilePath());
        setFileName(msg.getFileName());
        setFileSize(msg.getFileSize());
        setPlaintext("[链接]" + getTitle());
    }
    @Override
    public void downloadResource() {

    }
}
