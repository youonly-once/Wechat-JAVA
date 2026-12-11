package cn.shu.wechat.entity.subtype.app;

import cn.shu.wechat.dto.response.sync.AddMsgList;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;
import lombok.experimental.SuperBuilder;
import org.apache.commons.lang3.StringUtils;

/**
 * 链接/公众号文章消息（msgType=49, appMsgType=5）
 */
@EqualsAndHashCode(callSuper = true)
@Data
@SuperBuilder
@NoArgsConstructor
public class PictureOfAppMessage extends ProgramOfAppMessage {
    @Override
    public void prepareIncoming(AddMsgList msg) {
        super.prepareIncoming(msg);
        setFilePath(msg.getFilePath());
        setFileName(msg.getFileName());
        setFileSize(msg.getFileSize());
        msg.setPlainText(StringUtils.isNotEmpty(msg.getPlainText())?msg.getPlainText():"[小程序]图片");
        this.setPlaintext(msg.getPlainText());
    }


}
