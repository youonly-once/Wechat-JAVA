package cn.shu.wechat.entity.subtype;

import cn.shu.wechat.dto.response.sync.AddMsgList;
import lombok.*;
import lombok.experimental.SuperBuilder;

/**
 * 转账消息（msgType=49, appMsgType=2000）
 */
@EqualsAndHashCode(callSuper = true)
@Data
@SuperBuilder
@NoArgsConstructor
public class TransferMessage extends AppMessage {
}
