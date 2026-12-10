package cn.shu.wechat.entity.subtype;

import cn.shu.wechat.dto.response.sync.AddMsgList;
import cn.shu.wechat.entity.Message;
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
public class VideoMessage extends Message {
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

    @Override
    public void prepareIncoming(AddMsgList msg, IncomingContext ctx) {
        msg.setPlainText("[视频]");
        String fileName = msg.getMsgId();
        String ext = ".mp4";
        ctx.downloadFile(msg, fileName, ext);
        ctx.downloadThumImg(msg, fileName, ext);

        setFilePath(msg.getFilePath());
        setSlavePath(msg.getSlavePath());
        setImgHeight(msg.getImgHeight());
        setImgWidth(msg.getImgWidth());
        setPlayLength(msg.getPlayLength());
    }

}
