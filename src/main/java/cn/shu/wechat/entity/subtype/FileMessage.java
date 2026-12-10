package cn.shu.wechat.entity.subtype;

import cn.shu.wechat.dto.response.sync.AddMsgList;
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
public class FileMessage extends AppMessage {

    @TableField("file_path")
    private String filePath;

    @TableField("file_name")
    private String fileName;

    @TableField("file_size")
    private Long fileSize;

    @TableField("plain_name")
    private String plainName;

    @Override
    public void prepareIncoming(AddMsgList msg, IncomingContext ctx) {
        super.prepareIncoming(msg, ctx);
        setFilePath(msg.getFilePath());
        setFileName(msg.getFileName());
        setFileSize(msg.getFileSize());
    }
}
