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
 * 通过 JobDataMap 中的任务 ID 与 Bean 名称从 Spring 容器取出任务实现，并传入该任务配置的参数后执行。
 * 每次执行都会在 QUARTZ_JOB_LOG 中留下一条记录（RUNNING → SUCCESS / FAIL）。
 *
 * @author 舒新胜
 */
@Log4j2
public class WechatJobAdapter implements Job {

    /**
     * 任务配置 ID，同一个任务的多份配置靠它区分调度与日志。
     * Quartz 的 JobStore 以 properties 方式存储 JobDataMap，值必须是字符串。
     */
    public static final String TASK_ID_KEY = "wechatTaskId";

    public static final String BEAN_NAME_KEY = "wechatJobBeanName";

    /**
     * 任务参数值，JSON 数组字符串
     */
    public static final String PARAMS_KEY = "wechatJobParams";

    @Override
    public void execute(JobExecutionContext context) throws JobExecutionException {
        long taskId = parseTaskId(context.getMergedJobDataMap().getString(TASK_ID_KEY));
        String beanName = context.getMergedJobDataMap().getString(BEAN_NAME_KEY);
        String paramsJson = context.getMergedJobDataMap().getString(PARAMS_KEY);
        ScheduledTaskManager manager = manager();
        String logId = startLog(manager, taskId, context);
        long begin = System.currentTimeMillis();
        try {
            List<String> params = paramsJson == null || paramsJson.isBlank()
                    ? List.of() : JSON.parseArray(paramsJson, String.class);
            WechatJobTask task = SpringContextHolder.getBean(beanName, WechatJobTask.class);
            task.execute(params);
            long cost = System.currentTimeMillis() - begin;
            String message = "执行成功，耗时 " + cost + " ms";
            record(manager, logId, taskId, true, message, null);
            log.info("定时任务执行成功：{}（{}），耗时 {} ms", beanName, taskId, cost);
        } catch (Exception e) {
            long cost = System.currentTimeMillis() - begin;
            String message = "执行失败：" + e.getMessage() + "，耗时 " + cost + " ms";
            record(manager, logId, taskId, false, message, e);
            log.error("定时任务执行失败：{}（{}）", beanName, taskId, e);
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

    /**
     * 解析任务配置 ID，缺失时返回 -1（老版本残留的调度）
     */
    private long parseTaskId(String taskId) {
        if (taskId == null || taskId.isBlank()) {
            return -1L;
        }
        try {
            return Long.parseLong(taskId);
        } catch (NumberFormatException e) {
            return -1L;
        }
    }

    private String startLog(ScheduledTaskManager manager, long taskId, JobExecutionContext context) {
        if (manager == null) {
            return null;
        }
        Trigger trigger = context.getTrigger();
        return manager.recordExecutionStart(taskId,
                trigger.getKey().getName(), trigger.getKey().getGroup(),
                context.getFireInstanceId(),
                context.getScheduledFireTime() == null ? null : context.getScheduledFireTime().getTime());
    }

    private void record(ScheduledTaskManager manager, String logId, long taskId,
                        boolean success, String message, Throwable error) {
        if (manager == null) {
            return;
        }
        manager.recordExecution(taskId, success, message);
        manager.recordExecutionFinish(logId, success, message, error);
    }
}