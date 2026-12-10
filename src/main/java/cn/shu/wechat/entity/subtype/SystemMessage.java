package cn.shu.wechat.entity.subtype;

import cn.shu.wechat.dto.response.sync.AddMsgList;
import lombok.NoArgsConstructor;
import lombok.experimental.SuperBuilder;

/**
 * 系统消息（msgType=10000）：撤回提示、公告、入群/退群通知等
 */
@NoArgsConstructor
@SuperBuilder
public class SystemMessage extends cn.shu.wechat.entity.Message {

    @Override
    public void prepareIncoming(AddMsgList msg, IncomingContext ctx) {
        msg.setPlainText(msg.getContent());
        this.setPlaintext(msg.getContent());
    }
}
