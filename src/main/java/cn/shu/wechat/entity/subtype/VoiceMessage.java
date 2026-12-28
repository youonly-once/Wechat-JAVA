package cn.shu.wechat.entity.subtype;

import cn.shu.wechat.api.DownloadTools;
import cn.shu.wechat.dto.response.sync.AddMsgList;
import cn.shu.wechat.entity.Message;
import com.baomidou.mybatisplus.annotation.TableField;
import lombok.AllArgsConstructor;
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
public class VoiceMessage extends Message implements ResourceMessageInterface {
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

    @TableField(exist = false)
    /*
      语音转发时发送出去的文件名
     */
    private String fileName;

    @Override
    public void prepareIncoming(AddMsgList msg) {
        msg.setPlainText("[语音]");
        setVoiceLength(msg.getVoiceLength());
        setPlaintext("[语音]"+Math.max(1, Math.round(msg.getVoiceLength() / 1000.0))+"秒");

    }

    @Override
    public void downloadResource() {
        String filePath = DownloadTools.downloadFile(this, getExt());
        setFilePath(filePath);
    }

    @Override
    public String getSlavePath() {
        return "";
    }

    @Override
    public Long getFileSize() {
        return 0L;
    }

    @Override
    public String getExt() {
        return  ".mp3";
    }
}
