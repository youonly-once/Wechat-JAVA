package cn.shu.wechat.entity.subtype.app;

import cn.shu.wechat.api.DownloadTools;
import cn.shu.wechat.constant.WxRespConstant;
import cn.shu.wechat.dto.response.sync.AddMsgList;
import cn.shu.wechat.entity.subtype.ResourceMessageInterface;
import cn.shu.wechat.utils.XmlStreamUtil;
import com.baomidou.mybatisplus.annotation.TableField;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.experimental.SuperBuilder;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;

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
@AllArgsConstructor
public class AppMessage extends cn.shu.wechat.entity.Message implements ResourceMessageInterface {

    protected AppMessage(){

    }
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
    private Long fileSize;
    private  String fileName;


    private String mediaId;
    @Override
    public void prepareIncoming(AddMsgList msg) {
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
        this.setMsgDesc(WxRespConstant.WXReceiveMsgCodeOfAppEnum
                    .getByCode(this.getAppMsgType()).getCode());

        Object desc = map.get("msg.appmsg.des");
        Object url = map.get("msg.appmsg.url");
        Object title = map.get("msg.appmsg.title");
        if (title==null || StringUtils.isEmpty(title.toString())){
            if (StringUtils.isNotEmpty(msg.getContent())){
                title = msg.getContent();
            }else{
                title = map.get("msg.appmsg.des");
            }
        }
        Object thumbUrl = map.get("msg.appmsg.thumburl");
        Object sourceIconUrl = map.get("msg.appmsg.weappinfo.weappiconurl");
        Object sourceName = map.get("msg.appmsg.sourcedisplayname");
        if (sourceName==null || StringUtils.isEmpty(sourceName.toString())){
            sourceName = map.get("msg.appinfo.appname");
        }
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
        this.setMediaId(msg.getMediaId());
    }
    @Override
    public void downloadResource() {

        String path = DownloadTools.downloadFile(this, this.getExt());
        this.setFilePath(path);

    }

    @Override
    public String getSlavePath() {
        return "";
    }

    @Override
    public String getExt() {
        return ".gif";
    }
}
