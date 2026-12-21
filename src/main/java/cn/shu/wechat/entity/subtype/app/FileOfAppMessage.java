package cn.shu.wechat.entity.subtype.app;

import cn.shu.wechat.api.DownloadTools;
import cn.shu.wechat.dto.response.sync.AddMsgList;
import cn.shu.wechat.entity.subtype.ResourceMessageInterface;
import cn.shu.wechat.entity.subtype.MessageFactory;
import cn.shu.wechat.utils.ExecutorServiceUtil;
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
public class FileOfAppMessage extends AppMessage implements ResourceMessageInterface {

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
        //附件 XML 中的 md5，用于入库后按内容去重复用本地文件
        setFileMd5(MessageFactory.parseFileMd5(msg,"msg.appmsg.md5"));
    }


    @Override
    public String getExt() {
        String fileName = this.getFileName();
        if (fileName == null) {
            return "";
        }
        int i = fileName.lastIndexOf(".");
        if (i != -1) {
            return fileName.substring(i);
        }
        return "";
    }
    @Override
    public void downloadResource() {
        //命中历史下载记录时复用本地文件，避免同一份文件重复下载
        if (DownloadTools.reuseDownloadedByMd5(this, getFileMd5())) {
            return;
        }
        String path = DownloadTools.getDownloadFilePath(this ,this.getMsgId(), getExt());
        setFilePath(path);
        setFilePath(DownloadTools.downloadFile(this, getExt(),
                task -> ExecutorServiceUtil.getGlobalExecutorService().execute(() -> DownloadTools.writeBackFileMd5(this, this.getFilePath()))));
    }
}
