package cn.shu.wechat.entity.subtype;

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
public class LinkMessage extends AppMessage {
    // prepareIncoming 由 AppMessage 统一处理 + prepareByAppMsgType(LINK) 自动分派
}
