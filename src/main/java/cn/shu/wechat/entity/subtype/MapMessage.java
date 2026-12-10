package cn.shu.wechat.entity.subtype;

import cn.shu.wechat.constant.WxRespConstant;
import cn.shu.wechat.dto.response.sync.AddMsgList;
import cn.shu.wechat.utils.XmlStreamUtil;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;
import lombok.experimental.SuperBuilder;
import lombok.extern.slf4j.Slf4j;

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
public class MapMessage extends AppMessage {

    private String msgJson;
    @Override
    public void prepareIncoming(AddMsgList msg, IncomingContext ctx) {
        //地图有图片消息展示
        Map<String, Object> map = XmlStreamUtil.toMap(msg.getOriContent());
        String url = msg.getUrl();
        String title = map.get("msg.location.attr.poiname").toString();
        String ext = ".gif";
        String fileName = msg.getMsgId();
        ctx.downloadFile(msg, fileName, ext);
        this.setPlaintext("[地图]" + title);

        this.setFileName(msg.getFileName());
        this.setFileSize(msg.getFileSize());
        this.setUrl(url);
        this.setTitle(title);
        this.setThumbUrl(msg.getFilePath());
    }
}
