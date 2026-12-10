package cn.shu.wechat.entity.subtype;

import cn.shu.wechat.api.ContactsTools;
import cn.shu.wechat.core.Core;
import cn.shu.wechat.dto.response.sync.AddMsgList;
import cn.shu.wechat.entity.Message;
import cn.shu.wechat.utils.EmojiUtil;
import lombok.NoArgsConstructor;
import lombok.experimental.SuperBuilder;

/**
 * 文本消息（msgType=1）
 * <p>
 * 入站处理逻辑（从 MsgCenter switch MSGTYPE_TEXT 搬来）：
 * ① Emoji 格式化 ② @我检测 ③ plaintext 赋值
 */
@NoArgsConstructor
@SuperBuilder
public class TextMessage extends Message {

    @Override
    public void prepareIncoming(AddMsgList msg, IncomingContext ctx) {
        EmojiUtil.emojiFormatter(msg);

        // ====== textMsgFormat：@我检测 ======
        String content = msg.getContent();
        String myGroupNick = ContactsTools.getMemberDisplayNameOfGroup(msg.getFromUserName(), Core.getUserName());
        if (myGroupNick != null && content.contains("@" + myGroupNick + "\u2005")) {
            msg.setMentionMe(true);
            String otherNick = ContactsTools.getMemberDisplayNameOfGroup(msg.getFromUserName(), msg.getMemberName());
            msg.setMentionMeUserNickName(otherNick);
        }

        msg.setPlainText(msg.getContent());
        setPlaintext(msg.getPlainText());
    }

}
