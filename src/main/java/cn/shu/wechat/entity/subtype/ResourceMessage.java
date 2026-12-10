package cn.shu.wechat.entity.subtype;

import cn.shu.wechat.dto.response.sync.AddMsgList;
import cn.shu.wechat.entity.Message;
import com.baomidou.mybatisplus.annotation.TableField;
import lombok.*;
import lombok.experimental.SuperBuilder;

/**
 * 资源类消息中间类
 * <p>
 * 持有文件路径字段，被 MediaMessage（图片/视频）、VoiceMessage（语音）、EmoticonMessage（表情）继承。
 * <p>
 * 注意：FileMessage 虽然也有文件，但因继承 AppMessage（msgType=49 中间类），
 * 无法同时继承本类，故在 FileMessage 内独立声明 filePath。
 */
@EqualsAndHashCode(callSuper = true)
@Data
@SuperBuilder
@NoArgsConstructor
@AllArgsConstructor
public class ResourceMessage extends Message {

    /**
     * 资源文件本地保存路径
     * 图片/视频/语音/表情等下载后的本地绝对路径
     */
    @TableField("file_path")
    private String filePath;

    @Override
    public void prepareIncoming(AddMsgList msg, IncomingContext ctx) {

    }
}
