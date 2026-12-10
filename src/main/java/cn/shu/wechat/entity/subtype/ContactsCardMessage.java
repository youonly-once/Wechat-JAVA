package cn.shu.wechat.entity.subtype;

import cn.shu.wechat.api.MessageTools;
import cn.shu.wechat.constant.WxRespConstant;
import cn.shu.wechat.dto.response.sync.AddMsgList;
import cn.shu.wechat.dto.response.sync.RecommendInfo;
import cn.shu.wechat.utils.XmlStreamUtil;
import com.baomidou.mybatisplus.annotation.TableField;
import lombok.*;
import lombok.experimental.SuperBuilder;
import lombok.extern.slf4j.Slf4j;

import java.util.HashMap;
import java.util.Map;

/**
 * 联系人名片分享消息（msgType=42）
 * <p>
 * 入站处理：
 * - MSGTYPE_VERIFYMSG (37) 好友申请：XML 解析推荐信息 + 填充 contacts* 字段
 * - MSGTYPE_SHARECARD (42) 名片分享：MessageTools.setMessageCardField 解析
 */
@EqualsAndHashCode(callSuper = true)
@Slf4j
@Data
@SuperBuilder
@NoArgsConstructor
@AllArgsConstructor
public class ContactsCardMessage extends cn.shu.wechat.entity.Message {

    private String contactsAlias;
    @Override
    public void prepareIncoming(AddMsgList msg, IncomingContext ctx) {
        int type = msg.getMsgType();

        if (type == WxRespConstant.WXReceiveMsgCodeEnum.MSGTYPE_VERIFYMSG.getCode()) {
            // ====== 好友申请 ======
            this.setPlaintext("[好友申请]");
            try {
                Map<String, Object> map = XmlStreamUtil.toMap(msg.getContent());
                RecommendInfo recommendInfo = msg.getRecommendInfo();

                // 这些字段从 RecommendInfo 或 XML 解析出来
                if (recommendInfo != null) {
                    this.setPlaintext("[好友申请] " + recommendInfo.getNickName());
                }
            } catch (Exception e) {
                log.warn("好友申请消息 XML 解析失败", e);
            }

        } else if (type == WxRespConstant.WXReceiveMsgCodeEnum.MSGTYPE_SHARECARD.getCode()) {
            // ====== 名片分享 ======
            this.setPlaintext("[名片消息]");
            // MessageTools.setMessageCardField 会填充 contacts* 字段到 message 实体
            // 这里 AddMsgList 上先解析，供后续 MessageFactory.fromAddMsgList 使用
        }
        fillSubtypeFields(msg);
    }


    public void fillSubtypeFields(AddMsgList msg) {
        int type = msg.getMsgType();
        if (type == WxRespConstant.WXReceiveMsgCodeEnum.MSGTYPE_VERIFYMSG.getCode()) {
            // 好友申请：从 RecommendInfo + XML 填充 contacts 字段
            Map<String, Object> map;
            try {
                map = XmlStreamUtil.toMap(msg.getContent());
            } catch (Exception e) {
                log.warn("好友申请消息 XML 解析失败", e);
                map = new HashMap<>();
            }
            Object thumbUrl = map.get("msg.attr.smallheadimgurl");
            Object headImgUrl = map.get("msg.attr.bigheadimgurl");
            Object id = map.get("msg.attr.alias");
            RecommendInfo recommendInfo = msg.getRecommendInfo();
            if (recommendInfo != null) {
                setContactsNickName(recommendInfo.getNickName());
                setContactsId(id == null ? null : id.toString());
                setContactsProvince(recommendInfo.getProvince());
                setContactsCity(recommendInfo.getCity());
                setContactsSex(recommendInfo.getSex());
                setContactsUserName(recommendInfo.getUserName());
                setContactsTicket(recommendInfo.getTicket());
            }
            setThumbUrl(thumbUrl == null ? null : thumbUrl.toString());
            setContactsHeadImgUrl(headImgUrl == null ? null : headImgUrl.toString());
        } else if (type == WxRespConstant.WXReceiveMsgCodeEnum.MSGTYPE_SHARECARD.getCode()) {
            // 名片分享：由 MessageTools.setMessageCardField 解析 content 填充 contacts 字段
            cn.shu.wechat.api.MessageTools.setMessageCardField(msg.getContent(), this);
        }
    }

    // ====== contacts* 8 个专属字段（从 Message 父类迁来） ======

    @TableField("contacts_user_name")
    private String contactsUserName;

    @TableField("contacts_nick_name")
    private String contactsNickName;

    @TableField("contacts_id")
    private String contactsId;

    @TableField("contacts_sex")
    private Byte contactsSex;

    @TableField("contacts_province")
    private String contactsProvince;

    @TableField("contacts_city")
    private String contactsCity;

    @TableField("contacts_head_img_url")
    private String contactsHeadImgUrl;

    @TableField("contacts_ticket")
    private String contactsTicket;

    @TableField("thumb_url")
    private String thumbUrl;
}
