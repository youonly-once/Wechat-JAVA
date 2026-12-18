package cn.shu.wechat.task.schedule;

import cn.shu.wechat.utils.SpringContextHolder;
import com.alibaba.fastjson.JSON;
import lombok.extern.log4j.Log4j2;
import org.quartz.Job;
import org.quartz.JobExecutionContext;
import org.quartz.JobExecutionException;
import org.quartz.Trigger;

import java.util.List;

/**
 * Quartz 与注解任务之间的适配器。
 * 通过 JobDataMap 中的 Bean 名称从 Spring 容器取出任务实现，并传入该任务的参数后执行。
 * 每次执行都会在 QUARTZ_JOB_LOG 中留下一条记录（RUNNING → SUCCESS / FAIL）。
 *
 * @author 舒新胜
 */
@Log4j2
public class WechatJobAdapter implements Job {

    public static final String BEAN_NAME_KEY = "wechatJobBeanName";

    /**
     * 任务参数值，JSON 数组字符串
     */
    public static final String PARAMS_KEY = "wechatJobParams";

    @Override
    public void execute(JobExecutionContext context) throws JobExecutionException {
        String beanName = context.getMergedJobDataMap().getString(BEAN_NAME_KEY);
        String paramsJson = context.getMergedJobDataMap().getString(PARAMS_KEY);
        ScheduledTaskManager manager = manager();
        String logId = startLog(manager, beanName, context);
        long begin = System.currentTimeMillis();
        try {
            List<String> params = paramsJson == null || paramsJson.isBlank()
                    ? List.of() : JSON.parseArray(paramsJson, String.class);
            WechatJobTask task = SpringContextHolder.getBean(beanName, WechatJobTask.class);
            task.execute(params);
            long cost = System.currentTimeMillis() - begin;
            String message = "执行成功，耗时 " + cost + " ms";
            record(manager, logId, beanName, true, message, null);
            log.info("定时任务执行成功：{}，耗时 {} ms", beanName, cost);
        } catch (Exception e) {
            long cost = System.currentTimeMillis() - begin;
            String message = "执行失败：" + e.getMessage() + "，耗时 " + cost + " ms";
            record(manager, logId, beanName, false, message, e);
            log.error("定时任务执行失败：{}", beanName, e);
            throw new JobExecutionException(e, false);
        }
    }

    private ScheduledTaskManager manager() {
        try {
            return SpringContextHolder.getBean(ScheduledTaskManager.class);
        } catch (Exception e) {
            log.warn("获取定时任务管理器失败", e);
            return null;
        }
    }

    private String startLog(ScheduledTaskManager manager, String beanName, JobExecutionContext context) {
        if (manager == null) {
            return null;
        }
        Trigger trigger = context.getTrigger();
        return manager.recordExecutionStart(beanName,
                trigger.getKey().getName(), trigger.getKey().getGroup(),
                context.getFireInstanceId(),
                context.getScheduledFireTime() == null ? null : context.getScheduledFireTime().getTime());
    }

    private void record(ScheduledTaskManager manager, String logId, String beanName,
                        boolean success, String message, Throwable error) {
        if (manager == null) {
            return;
        }
        manager.recordExecution(beanName, success, message);
        manager.recordExecutionFinish(logId, success, message, error);
    }
}