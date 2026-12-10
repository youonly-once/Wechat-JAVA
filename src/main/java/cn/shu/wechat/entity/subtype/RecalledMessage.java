package cn.shu.wechat.entity.subtype;

import cn.shu.wechat.dto.response.sync.AddMsgList;
import cn.shu.wechat.utils.XmlStreamUtil;
import lombok.NoArgsConstructor;
import lombok.experimental.SuperBuilder;
import lombok.extern.slf4j.Slf4j;

import java.util.Map;

/**
 * 撤回消息提示（msgType=10002）
 * <p>
 * 入站处理：解析 XML 取 sysmsg.revokemsg.replacemsg 作为 plaintext
 */
@Slf4j
@NoArgsConstructor
@SuperBuilder
public class RecalledMessage extends SystemMessage {

    @Override
    public void prepareIncoming(AddMsgList msg, IncomingContext ctx) {
        try {
            Map<String, Object> map = XmlStreamUtil.toMap(msg.getContent());
            msg.setContentMap(map);
            Object replaceMsg = map.get("sysmsg.revokemsg.replacemsg");
            if (replaceMsg != null) {
                msg.setPlainText(replaceMsg.toString());
            } else {
                msg.setPlainText("[撤回消息]");
            }
        } catch (Exception e) {
            log.warn("撤回消息 XML 解析失败", e);
            msg.setPlainText("[撤回消息]");
        }
        this.setContentMap(msg.getContentMap());
        this.setPlaintext(msg.getPlainText());
    }
}
