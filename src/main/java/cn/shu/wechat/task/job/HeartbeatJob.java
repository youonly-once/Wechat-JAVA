package cn.shu.wechat.task.job;

import cn.shu.wechat.task.schedule.WechatJob;
import cn.shu.wechat.task.schedule.WechatJobTask;
import lombok.extern.log4j.Log4j2;

import java.util.List;

/**
 * 示例定时任务：每 10 分钟输出一次运行日志，用于验证调度是否正常。
 * 新增定时任务时，复制本类结构并修改注解与执行逻辑即可。
 *
 * @author 舒新胜
 */
@Log4j2
@WechatJob(
        name = "系统心跳日志",
        description = "每 10 分钟输出一次应用运行日志，用于验证定时任务调度是否正常",
        cron = "0 */10 * * * ?"
)
public class HeartbeatJob implements WechatJobTask {

    @Override
    public void execute(List<String> params) {
        log.info("定时任务心跳：应用运行正常，当前时间 {}", System.currentTimeMillis());
    }
}