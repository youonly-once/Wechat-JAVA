package cn.shu.wechat.entity.subtype.app;

import cn.shu.wechat.dto.response.sync.AddMsgList;
import cn.shu.wechat.entity.MessageResourceListener;
import com.baomidou.mybatisplus.annotation.TableField;
import lombok.*;
import lombok.experimental.SuperBuilder;

/**
 * 文件消息（msgType=49, appMsgType=6）
 */
@EqualsAndHashCode(callSuper = true)
@Data
@SuperBuilder
@NoArgsConstructor
@AllArgsConstructor
public class FileOfAppMessage extends AppMessage implements MessageResourceListener {

    @TableField("file_path")
    private String filePath;

    @TableField("file_name")
    private String fileName;

    @TableField("file_size")
    private Long fileSize;

    @TableField("plain_name")
    private String plainName;

    private String mediaId;

    private String fileMd5;

    @Override
    public void prepareIncoming(AddMsgList msg) {
        super.prepareIncoming(msg);
        setFilePath(msg.getFilePath());
        setFileName(msg.getFileName());
        setFileSize(msg.getFileSize());

        if (getTitle() != null) {
            msg.setMsgId(getTitle().toString());
        }
        int i = msg.getFileName().lastIndexOf(".");
        if (i != -1) {
            msg.setPlainText("[文件]" + getTitle());
        } else {
            msg.setPlainText("[文件]" + getTitle());
        }
        setPlaintext(msg.getPlainText());
        setMsgId(msg.getMsgId());
    }


    @Override
    public String getExt() {
        int i = this.getFileName().lastIndexOf(".");
        if (i != -1) {
            return this.getFileName().substring(i);
        }
        return "";
    }
}
