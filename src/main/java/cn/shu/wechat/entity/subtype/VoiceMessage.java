package cn.shu.wechat.entity.subtype;

import cn.shu.wechat.dto.response.sync.AddMsgList;
import cn.shu.wechat.entity.Message;
import com.baomidou.mybatisplus.annotation.TableField;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.experimental.SuperBuilder;

/**
 * 语音消息（msgType=34）
 * <p>
 * 入站处理逻辑：设 plaintext="[语音]" → 下载 mp3 文件
 */
@Data
@SuperBuilder
@NoArgsConstructor
@AllArgsConstructor
public class VoiceMessage extends Message {
    /**
     * 资源文件本地保存路径
     * 图片/视频/语音/表情等下载后的本地绝对路径
     */
    @TableField("file_path")
    private String filePath;

    @TableField("voice_length")
    private Long voiceLength;

    @TableField("voice_text")
    private String voiceText;

    @Override
    public void prepareIncoming(AddMsgList msg, IncomingContext ctx) {
        msg.setPlainText("[语音]");
        String fileName = msg.getMsgId();
        String ext = ".mp3";
        ctx.downloadFile(msg, fileName, ext);
        setFilePath(msg.getFilePath());
        setVoiceLength(msg.getVoiceLength());

    }

}
