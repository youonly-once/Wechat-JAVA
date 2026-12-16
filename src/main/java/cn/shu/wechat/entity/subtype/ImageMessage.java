package cn.shu.wechat.entity.subtype;

import cn.shu.wechat.api.DownloadTools;
import cn.shu.wechat.dto.response.sync.AddMsgList;
import cn.shu.wechat.entity.Message;
import com.baomidou.mybatisplus.annotation.TableField;
import lombok.*;
import lombok.experimental.SuperBuilder;

/**
 * 图片消息（msgType=3）
 * <p>
 * 入站处理逻辑：设 plaintext="[图片]" → 下载缩略图 → 下载主文件
 */
@EqualsAndHashCode(callSuper = true)
@Data
@SuperBuilder
@NoArgsConstructor
@AllArgsConstructor
public class ImageMessage extends Message implements ResourceMessageInterface {
    /**
     * 资源文件本地保存路径
     * 图片/视频/语音/表情等下载后的本地绝对路径
     */
    /**
     * 缩略图/小图路径
     */
    @TableField("slave_path")
    private String slavePath;

    /**
     * 缩略图高度（像素）
     */
    @TableField("img_height")
    private Integer imgHeight;

    /**
     * 缩略图宽度（像素）
     */
    @TableField("img_width")
    private Integer imgWidth;

    /**
     * 缩略图 URL（图片/视频/链接/名片等类型共享）
     * MediaMessage 继承链上的 ImageMessage / VideoMessage / MicroVideoMessage 都使用此字段
     */
    @TableField("thumb_url")
    private String thumbUrl;

    @TableField("file_path")
    private String filePath;

    private String mediaId;

    private String desc;

    private String fileMd5;

    @Override
    public void prepareIncoming(AddMsgList msg) {
        this.setPlaintext("[图片]");

        setImgHeight(msg.getImgHeight());
        setImgWidth(msg.getImgWidth());
    }

    @Override
    public void downloadResource() {
        String slavePath = DownloadTools.downloadThumImg(this, getExt());
        String filePath = DownloadTools.downloadFile(this, getExt());
        this.setFilePath(filePath);
        this.setSlavePath(slavePath);
    }

    @Override
    public Long getFileSize() {
        return 0L;
    }


    @Override
    public String getExt() {
        return ".gif";
    }


}
