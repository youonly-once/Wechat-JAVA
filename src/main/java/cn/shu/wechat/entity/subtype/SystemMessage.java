package cn.shu.wechat.entity.subtype;

import cn.shu.wechat.dto.response.sync.AddMsgList;
import lombok.NoArgsConstructor;
import lombok.experimental.SuperBuilder;
import org.apache.commons.lang3.StringUtils;

/**
 * 系统消息（msgType=10000）：撤回提示、公告、入群/退群通知等
 */
@NoArgsConstructor
@SuperBuilder
public class SystemMessage extends cn.shu.wechat.entity.Message {
    public SystemMessage(String content) {
        this.setPlaintext(content);
    }
    @Override
    public void prepareIncoming(AddMsgList msg) {
        msg.setPlainText(msg.getContent());
        if (StringUtils.isEmpty(this.getPlaintext())) {
            this.setPlaintext(msg.getContent());
        }

    }
}
