package cn.shu.wechat.entity.subtype.app;

import cn.shu.wechat.api.DownloadTools;
import cn.shu.wechat.dto.response.sync.AddMsgList;
import cn.shu.wechat.entity.MessageResourceListener;
import com.baomidou.mybatisplus.annotation.TableField;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;
import lombok.experimental.SuperBuilder;

/**
 * 文件消息（msgType=49, appMsgType=6）
 */
@EqualsAndHashCode(callSuper = true)
@Data
@SuperBuilder
@NoArgsConstructor
@AllArgsConstructor
public class ProgramOfAppMessage extends AppMessage implements MessageResourceListener {

    @TableField("file_path")
    private String filePath;

    @TableField("file_name")
    private String fileName;

    @TableField("file_size")
    private Long fileSize;

    @TableField("plain_name")
    private String plainName;

    @Override
    public void prepareIncoming(AddMsgList msg) {
        super.prepareIncoming(msg);
        setFilePath(msg.getFilePath());
        setFileName(msg.getFileName());
        setFileSize(msg.getFileSize());
        msg.setPlainText("[小程序]" + getTitle());
        this.setPlaintext(msg.getPlainText());
    }


    @Override
    public void downloadResource() {

        String path = DownloadTools.downloadFileByMsg(this, getExt());
        this.setFilePath(path);
    }
}
