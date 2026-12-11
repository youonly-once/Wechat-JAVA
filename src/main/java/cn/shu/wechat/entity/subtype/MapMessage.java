package cn.shu.wechat.entity.subtype;

import cn.shu.wechat.api.DownloadTools;
import cn.shu.wechat.constant.DownloadType;
import cn.shu.wechat.constant.WxURLEnum;
import cn.shu.wechat.dto.response.sync.AddMsgList;
import cn.shu.wechat.entity.Message;
import cn.shu.wechat.entity.MessageResourceListener;
import cn.shu.wechat.swing.adapter.message.map.MessageMapViewHolder;
import cn.shu.wechat.task.DownloadManager;
import cn.shu.wechat.task.DownloadTask;
import cn.shu.wechat.utils.XmlStreamUtil;
import com.baomidou.mybatisplus.annotation.TableField;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;
import lombok.experimental.SuperBuilder;
import lombok.extern.slf4j.Slf4j;

import javax.swing.*;
import java.util.Map;

/**
 * 撤回消息提示（msgType=10002）
 * <p>
 * 入站处理：解析 XML 取 sysmsg.revokemsg.replacemsg 作为 plaintext
 */
@EqualsAndHashCode(callSuper = true)
@Slf4j
@NoArgsConstructor
@SuperBuilder
@Data
public class MapMessage extends Message implements MessageResourceListener {
    @TableField("desc")
    private String desc;

    @TableField("url")
    private String url;

    @TableField("title")
    private String title;

    @TableField("thumb_url")
    private String thumbUrl;

    @TableField("img_height")
    private Integer imgHeight;

    @TableField("img_width")
    private Integer imgWidth;

    private String filePath;
    private String slavePath;

    private Long FileSize;

    private  String fileName;



    @Override
    public void prepareIncoming(AddMsgList msg) {
        //地图有图片消息展示
        /*
             <?xml version="1.0" encoding="UTF-8" standalone="no"?>
            <msg>

                <location adcode="500157" buildingId="" cityname="重庆市" floorName="" isFromPoiList="true"
                label="重庆市两江新区锦橙路22号附2号劲力五星城后门"
                maptype="roadmap" poiBusinessHour="09:00-23:30"
                poiCategoryTips="美食:火锅" poiPhone="023-88757348"
                poiPriceTips="84" poiid="qqmap_1038273098373603626"
                poiname="八娃子老火锅" scale="15" x="29.605137" y="106.496742"/>

            </msg>

         * */
        Map<String, Object> map = XmlStreamUtil.toMap(msg.getOriContent());
        String url = msg.getUrl();
        String label = map.get("msg.location.attr.label").toString();
        String title = map.get("msg.location.attr.poiname").toString();
        String ext = ".gif";
        String fileName = msg.getMsgId();

        //下载图片URL 去掉前面的:<br/>
        String downLoadRelativeUrl = msg.getContent().substring(msg.getContent().indexOf(":<br/>") + ":<br/>".length());
        msg.setContent(WxURLEnum.WX2_BASE_URL.getUrl() + downLoadRelativeUrl);

        this.setPlaintext("[地图]" + title);
        this.setDesc(label);
        this.setFileName(msg.getFileName());
        this.setFileSize(msg.getFileSize());
        //点击链接URL
        this.setUrl(url);
        this.setTitle(title);
        //下载图片URL
        this.setThumbUrl(msg.getContent());
        this.setImgWidth(640);
        this.setImgHeight(640);

    }


    @Override
    public void downloadResource() {
        String filePath = DownloadTools.downloadFile(this, getExt());
        this.setFilePath(filePath);

        String slavePath = DownloadTools.getDownloadFilePath(this, this.getMsgId(),".slave"+getExt());
        this.setSlavePath(slavePath);
        DownloadTask<Boolean> cropIconTask = new DownloadTask<>();
        cropIconTask.setMsg(this);
        cropIconTask.setMaxHeight(MessageMapViewHolder.maxHeight);
        cropIconTask.setMaxWidth(MessageMapViewHolder.maxWidth);
        cropIconTask.setType(DownloadType.CROP_ICON);
        DownloadManager.submit(cropIconTask);

    }

    @Override
    public String getExt() {
        return ".gif";
    }
}
