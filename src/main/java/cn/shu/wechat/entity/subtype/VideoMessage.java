package cn.shu.wechat.entity.subtype;

import cn.shu.wechat.api.DownloadTools;
import cn.shu.wechat.dto.response.sync.AddMsgList;
import cn.shu.wechat.entity.Message;
import cn.shu.wechat.utils.ExecutorServiceUtil;
import cn.shu.wechat.utils.MediaUtil;
import com.baomidou.mybatisplus.annotation.TableField;
import lombok.*;
import lombok.experimental.SuperBuilder;

/**
 * 小视频消息（msgType=43）
 * <p>
 * 入站处理逻辑：设 plaintext="[视频]" → 下载主文件 → 下载缩略图
 */
@EqualsAndHashCode(callSuper = true)
@Data
@SuperBuilder
@NoArgsConstructor
@AllArgsConstructor
public class VideoMessage extends Message implements ResourceMessageInterface {
    /**
     * 资源文件本地保存路径
     * 图片/视频/语音/表情等下载后的本地绝对路径
     */
    @TableField("file_path")
    private String filePath;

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

    /**
     * 视频时长（毫秒）
     */
    @TableField("play_length")
    private Long playLength;

    private Long fileSize;

    private String mediaId;

    private String fileMd5;


    @Override
    public void prepareIncoming(AddMsgList msg) {
        msg.setPlainText("[视频]");
        setImgHeight(msg.getImgHeight());
        setImgWidth(msg.getImgWidth());
        setPlayLength(msg.getPlayLength());
        setPlaintext("[视频]"+ MediaUtil.getSecString(msg.getPlayLength()));
    }


    @Override
    public String getExt() {
        return  ".mp4";
    }

    @Override
    public void downloadResource() {
        //命中历史下载记录时复用本地文件，避免同一份文件重复下载

        String slavePath = DownloadTools.downloadThumImg(this, ".gif");
        setSlavePath(slavePath);

        if (DownloadTools.reuseDownloadedByMd5(this, getFileMd5())) {
            return;
        }
        setFilePath(DownloadTools.getDownloadFilePath(this ,this.getMsgId(), getExt()));
        DownloadTools.downloadFile(this, getExt(),
                task -> ExecutorServiceUtil.getGlobalExecutorService().execute(() -> DownloadTools.writeBackFileMd5(this, this.getFilePath())));


    }
}
