package cn.shu.wechat.entity.subtype;

import cn.shu.wechat.dto.response.sync.AddMsgList;
import cn.shu.wechat.entity.Message;
import com.baomidou.mybatisplus.annotation.TableField;
import lombok.*;
import lombok.experimental.SuperBuilder;

/**
 * 表情消息（msgType=47）
 * <p>
 * 入站处理逻辑：设 plaintext="[表情]" → 下载 gif 文件
 */
@EqualsAndHashCode(callSuper = true)
@NoArgsConstructor
@SuperBuilder
@AllArgsConstructor
@Data
public class EmoticonMessage extends ImageMessage {
    /**
     * 资源文件本地保存路径
     * 图片/视频/语音/表情等下载后的本地绝对路径
     */
    @TableField("file_path")
    private String filePath;

    @Override
    public void prepareIncoming(AddMsgList msg, IncomingContext ctx) {
        this.setPlaintext("[表情]");
        String fileName = msg.getMsgId();
        String ext = ".gif";
        ctx.downloadFile(msg, fileName, ext);

        setImgHeight(msg.getImgHeight());
        setImgWidth(msg.getImgWidth());
        setFilePath(msg.getFilePath());
    }

}
