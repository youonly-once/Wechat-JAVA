package cn.shu.wechat.task.job;

import cn.shu.wechat.api.ContactsTools;
import cn.shu.wechat.api.MessageTools;
import cn.shu.wechat.constant.WxReqParamsConstant;
import cn.shu.wechat.core.Core;
import cn.shu.wechat.dto.response.msg.send.WebWXSendMsgResponse;
import cn.shu.wechat.entity.Contacts;
import cn.shu.wechat.entity.subtype.TextMessage;
import cn.shu.wechat.task.schedule.JobParamType;
import cn.shu.wechat.task.schedule.WechatJob;
import cn.shu.wechat.task.schedule.WechatJobTask;
import lombok.extern.log4j.Log4j2;
import org.apache.commons.lang3.RandomUtils;

import java.util.List;

/**
 * 定时发送消息：按 Cron 表达式向指定联系人发送一条文本消息。
 * 参数 1 为接收人备注名（匹配不到备注时按显示名兜底），参数 2 为消息内容。
 *
 * @author 舒新胜
 */
@Log4j2
@WechatJob(
        name = "定时发送消息",
        description = "按 Cron 表达式给指定联系人发送一条文本消息，接收人按备注名匹配",
        cron = "0 0 9 * * ?",
        params = {
                @WechatJob.JobParam(name = "接收人备注名", type = JobParamType.CONTACT,
                        description = "按备注名匹配，未命中时用显示名兜底"),
                @WechatJob.JobParam(name = "消息内容", type = JobParamType.MULTILINE,
                        description = "支持多行文本")
        }
)
public class SendMessageJob implements WechatJobTask {

    @Override
    public void execute(List<String> params) throws Exception {
        String remarkName = requireParam(params, 0, "接收人备注名");
        String content = requireParam(params, 1, "消息内容");

        if (Core.getUserName() == null) {
            throw new IllegalStateException("微信尚未登录，无法发送消息");
        }
        String userName = findUserNameByRemarkName(remarkName);
        if (userName == null) {
            throw new IllegalArgumentException("未找到备注名为「" + remarkName + "」的联系人，请检查任务的接收人参数");
        }
        Thread.sleep(RandomUtils.insecure().randomInt(1,1000*60*15));
        WebWXSendMsgResponse response = MessageTools.sendMsgByUserId(TextMessage.builder()
                .content(content)
                .msgType(WxReqParamsConstant.WXSendMsgCodeEnum.TEXT.getCode())
                .toUsername(userName)
                .build());

        if (response == null || response.getBaseResponse() == null) {
            throw new IllegalStateException("消息发送失败：无响应");
        }
        if (response.getBaseResponse().getRet() != 0) {
            throw new IllegalStateException("消息发送失败：" + response.getBaseResponse().getErrMsg());
        }
        log.info("定时消息已发送给「{}」（{}）：{}", remarkName, userName, content);
    }

    private String requireParam(List<String> params, int index, String label) {
        String value = params != null && index < params.size() ? params.get(index) : null;
        if (value == null || value.trim().isEmpty()) {
            throw new IllegalArgumentException("任务参数「" + label + "」不能为空");
        }
        return value.trim();
    }

    /**
     * 按备注名查找联系人，备注优先，未命中时用显示名（昵称/群名）兜底
     *
     * @return 联系人 UserName，未找到返回 null
     */
    private String findUserNameByRemarkName(String remarkName) {
        String matchedUserName = null;
        for (Contacts contacts : Core.getMemberMap().values()) {
            if (contacts == null || contacts.getUsername() == null
                    || contacts.getUsername().equals(Core.getUserName())) {
                continue;
            }
            String remark = ContactsTools.getContactRemarkNameByUserName(contacts);
            if (remark != null && remark.trim().equals(remarkName)) {
                return contacts.getUsername();
            }
            if (matchedUserName == null) {
                String displayName = ContactsTools.getContactDisplayNameByUserName(contacts);
                if (displayName != null && displayName.trim().equals(remarkName)) {
                    matchedUserName = contacts.getUsername();
                }
            }
        }
        return matchedUserName;
    }
}