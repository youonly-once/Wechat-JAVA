package cn.shu.wechat.entity.subtype;

import cn.shu.wechat.dto.response.sync.AddMsgList;
import lombok.NoArgsConstructor;
import lombok.experimental.SuperBuilder;

/**
 * 位置消息（msgType=48）
 * <p>
 * 入站处理：位置消息无法在桌面端直接展示坐标，仅设置固定提示文本入库，
 * 由渲染层按默认文本样式展示。
 */
@NoArgsConstructor
@SuperBuilder
public class LocationMessage extends cn.shu.wechat.entity.Message {

    private static final String PLAIN_TEXT = "[位置，请在手机上查看]";

    @Override
    public void prepareIncoming(AddMsgList msg) {
        msg.setPlainText(PLAIN_TEXT);
        this.setPlaintext(PLAIN_TEXT);
    }
}
