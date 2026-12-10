package cn.shu.wechat.entity.subtype;

import cn.shu.wechat.constant.WxRespConstant;
import cn.shu.wechat.dto.response.sync.AddMsgList;
import cn.shu.wechat.utils.XmlStreamUtil;
import com.alibaba.fastjson.JSON;
import com.baomidou.mybatisplus.annotation.TableField;
import lombok.*;
import lombok.experimental.SuperBuilder;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;

import java.util.HashMap;
import java.util.Map;

/**
 * 应用消息中间类（msgType=49）
 * <p>
 * 入站处理：先统一 XML 解析 msg.appmsg.* 节点，再按 appMsgType 细分。
 */
@EqualsAndHashCode(callSuper = true)
@Slf4j
@Data
@SuperBuilder
@NoArgsConstructor
@AllArgsConstructor
public class AppMessage extends cn.shu.wechat.entity.Message {

    @TableField("app_msg_type")
    private int appMsgType = 0;



    @TableField("desc")
    private String desc;

    @TableField("url")
    private String url;

    @TableField("title")
    private String title;

    @TableField("thumb_url")
    private String thumbUrl;

    @TableField("source_icon_url")
    private String sourceIconUrl;

    @TableField("source_name")
    private String sourceName;

    @TableField("img_height")
    private Integer imgHeight;

    @TableField("img_width")
    private Integer imgWidth;

    private String filePath;
    private Long FileSize;
    private  String fileName;
    @Override
    public void prepareIncoming(AddMsgList msg, IncomingContext ctx) {
        // ====== 统一 XML 解析 ======
        Map<String, Object> map = msg.getContentMap();
        if (map==null){
            try {
                map = XmlStreamUtil.toMap(msg.getContent());
            } catch (Exception e) {
                log.error(e.getMessage());
            }
            msg.setContentMap(map);
        }
        this.setAppMsgType(msg.getAppMsgType());

        Object desc = map.get("msg.appmsg.des");
        Object url = map.get("msg.appmsg.url");
        Object title = map.get("msg.appmsg.title");
        Object thumbUrl = map.get("msg.appmsg.thumburl");
        Object sourceIconUrl = map.get("msg.appmsg.weappinfo.weappiconurl");
        Object sourceName = map.get("msg.appmsg.sourcedisplayname");
        Object height = map.get("msg.appmsg.appattach.cdnthumbheight");
        Object width = map.get("msg.appmsg.appattach.cdnthumbwidth");

        // 解析结果回填到当前 AppMessage 实例
        this.setDesc(desc == null ? null : desc.toString());
        this.setUrl(url == null ? null : url.toString());
        this.setTitle(title == null ? null : title.toString());
        this.setThumbUrl(thumbUrl == null ? null : thumbUrl.toString());
        this.setSourceIconUrl(sourceIconUrl == null ? null : sourceIconUrl.toString());
        this.setSourceName(sourceName == null ? null : sourceName.toString());
        this.setImgHeight(height == null ? null : Integer.parseInt(height.toString()));
        this.setImgWidth(width == null ? null : Integer.parseInt(width.toString()));
        this.setFileName(msg.getFileName());
        this.setFileSize(msg.getFileSize());
        // ====== 按 appMsgType 细分 ======
        prepareByAppMsgType(msg, ctx, map, desc, url, title, thumbUrl, sourceIconUrl, sourceName);
    }


    /**
     * 子类 override 此方法处理 appMsgType 专属逻辑。
     * 默认行为：不做任何细分，由 {@link MessageFactory} 在构造阶段按 appMsgType 窄转。
     */
    protected void prepareByAppMsgType(AddMsgList msg, IncomingContext ctx,
                                       Map<String, Object> map,
                                       Object desc, Object url, Object title,
                                       Object thumbUrl, Object sourceIconUrl, Object sourceName) {
        WxRespConstant.WXReceiveMsgCodeOfAppEnum appType =
                WxRespConstant.WXReceiveMsgCodeOfAppEnum.getByCode(msg.getAppMsgType());

        if (appType == null) return;

        switch (appType) {
            case LINK:
                msg.setPlainText("[链接]" + title);
                break;

            case FILE:
                if (title != null) {
                    msg.setMsgId(title.toString());
                }
                int i = msg.getFileName().lastIndexOf(".");
                if (i != -1) {
                    String ext = msg.getFileName().substring(i);
                    msg.setPlainText("[文件]" + title);
                    ctx.downloadFile(msg, msg.getMsgId(), ext);
                } else {
                    msg.setPlainText("[文件]" + title);
                }
                break;

            case PROGRAM:
                msg.setPlainText("[小程序]" + title);
                ctx.downloadFileByMsg(msg, msg.getMsgId(), ".gif");
                break;

            case MUSIC:
                msg.setPlainText("[音乐]" + title);
                ctx.downloadFile(msg, msg.getMsgId(), ".gif");
                break;

            case PICTURE:
                msg.setPlainText(StringUtils.isNotEmpty(msg.getPlainText())?msg.getPlainText():"[小程序]图片");
                ctx.downloadFile(msg, msg.getMsgId(), ".gif");
                break;

            case TRANSFER:
                msg.setPlainText(desc == null ? "[微信转账]" : desc.toString());
                break;

            case OTHER:
                msg.setMsgType(WxRespConstant.WXReceiveMsgCodeEnum.MSGTYPE_TEXT.getCode());
                msg.setPlainText(msg.getContent());
                break;

            default:
                break;
        }

        this.setPlaintext(msg.getPlainText());

        // 将解析到的字段回写到 AddMsgList（供后续 fromAddMsgList 构造时读取）
        // 注意：这里只写 msg 上已有的 getter/setter，子类专属字段由 MessageFactory 后续填充
    }
}
