package cn.shu.wechat.task.schedule;

import com.alibaba.fastjson.JSON;
import jakarta.annotation.PostConstruct;
import lombok.extern.log4j.Log4j2;
import org.quartz.CronScheduleBuilder;
import org.quartz.JobBuilder;
import org.quartz.JobDetail;
import org.quartz.JobKey;
import org.quartz.Scheduler;
import org.quartz.Trigger;
import org.quartz.TriggerBuilder;
import org.quartz.TriggerKey;
import org.springframework.context.ApplicationContext;
import org.springframework.stereotype.Component;

import java.io.PrintWriter;
import java.io.StringWriter;
import java.text.SimpleDateFormat;
import java.util.Collections;
import java.util.Date;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;

/**
 * 定时任务管理器。
 * 负责扫描注解任务、同步配置、装载到 Quartz 以及执行结果记录。
 *
 * @author 舒新胜
 */
@Log4j2
@Component
public class ScheduledTaskManager {

    private static final String JOB_GROUP = "wechat-task";

    /**
     * Quartz 任务名与执行日志中的 JOB_NAME：同一个注解任务可以有多份配置，用配置 ID 区分
     */
    public static String jobKeyName(long taskId) {
        return "task-" + taskId;
    }

    private final Scheduler scheduler;
    private final ScheduledTaskRepository repository;
    private final ScheduledTaskLogRepository logRepository;
    private final ApplicationContext applicationContext;

    /**
     * Bean 名称 -> 任务实现
     */
    private final Map<String, WechatJobTask> jobBeans = new LinkedHashMap<>();

    /**
     * Bean 名称 -> 注解声明
     */
    private final Map<String, WechatJob> jobDefinitions = new LinkedHashMap<>();

    public ScheduledTaskManager(Scheduler scheduler, ScheduledTaskRepository repository,
                                ScheduledTaskLogRepository logRepository,
                                ApplicationContext applicationContext) {
        this.scheduler = scheduler;
        this.repository = repository;
        this.logRepository = logRepository;
        this.applicationContext = applicationContext;
    }

    @PostConstruct
    public void init() {
        markInterruptedLogs();
        try {
            scanJobBeans();
            syncTaskDefinitions();
            logRepository.migrateLegacyJobNames();
            restoreSchedules();
        } catch (Exception e) {
            log.error("初始化定时任务失败", e);
        } finally {
            startScheduler();
        }
    }

    /**
     * 上次运行若异常退出，日志会停留在 RUNNING，启动时统一标记为失败
     */
    private void markInterruptedLogs() {
        try {
            logRepository.markInterrupted(System.currentTimeMillis());
        } catch (Exception e) {
            log.warn("清理残留的定时任务执行日志失败", e);
        }
    }

    /**
     * 任务装载完成后再启动调度器，避免上下文未就绪时触发库中遗留的触发器
     */
    private void startScheduler() {
        try {
            if (!scheduler.isStarted()) {
                scheduler.start();
                log.info("定时任务调度器已启动");
            }
        } catch (Exception e) {
            log.error("启动定时任务调度器失败，任务暂不可用", e);
        }
    }

    /**
     * 扫描项目中含有 {@link WechatJob} 注解的 Bean
     */
    private void scanJobBeans() {
        Map<String, Object> beans = applicationContext.getBeansWithAnnotation(WechatJob.class);
        beans.forEach((beanName, bean) -> {
            WechatJob definition = applicationContext.findAnnotationOnBean(beanName, WechatJob.class);
            if (!(bean instanceof WechatJobTask task)) {
                log.warn("定时任务 {} 未实现 WechatJobTask 接口，已跳过", beanName);
                return;
            }
            jobBeans.put(beanName, task);
            jobDefinitions.put(beanName, definition);
        });
        log.info("已扫描到 {} 个注解定时任务：{}", jobBeans.size(), jobBeans.keySet());
    }

    /**
     * 将新扫描到的任务写入配置表；已存在配置仅同步名称和描述，不覆盖用户配置
     */
    private void syncTaskDefinitions() {
        jobDefinitions.forEach((beanName, definition) -> {
            try {
                List<ScheduledTask> existing = repository.findAllByBeanName(beanName);
                if (existing.isEmpty()) {
                    ScheduledTask task = new ScheduledTask();
                    task.setBeanName(beanName);
                    task.setTaskName(definition.name());
                    task.setDescription(definition.description());
                    task.setCron(definition.cron());
                    // 带参数的任务在用户填写参数前不启用，避免按默认 Cron 空参数执行失败
                    task.setEnabled(definition.params().length == 0);
                    repository.insert(task);
                    log.info("新增定时任务配置：{}（{}）", definition.name(), definition.cron());
                    return;
                }
                for (ScheduledTask task : existing) {
                    if (!Objects.equals(task.getTaskName(), definition.name())
                            || !Objects.equals(task.getDescription(), definition.description())) {
                        repository.updateMeta(task.getId(), definition.name(), definition.description());
                    }
                }
            } catch (Exception e) {
                log.error("同步定时任务配置失败：{}", beanName, e);
            }
        });
    }

    /**
     * 应用启动时按配置表恢复调度。
     * 任务配置持久化后，QRTZ_* 表中可能残留已停用、已移除或实现类已不存在的调度，一并清理。
     */
    private void restoreSchedules() {
        try {
            repository.findAll(true).forEach(task -> {
                if (task.isRemoved() || !task.isEnabled() || !jobBeans.containsKey(task.getBeanName())) {
                    removeStaleSchedule(task);
                    return;
                }
                try {
                    schedule(task);
                } catch (Exception e) {
                    log.error("恢复定时任务调度失败：{}", task.getTaskName(), e);
                }
            });
        } catch (Exception e) {
            log.error("读取定时任务配置失败", e);
        }
    }

    /**
     * 清理库中残留的任务调度：早期版本按 Bean 名称命名，这里一并删除
     */
    private void removeStaleSchedule(ScheduledTask task) {
        try {
            boolean deleted = task.getId() != null
                    && scheduler.deleteJob(JobKey.jobKey(jobKeyName(task.getId()), JOB_GROUP));
            boolean legacyDeleted = task.getBeanName() != null
                    && scheduler.deleteJob(JobKey.jobKey(task.getBeanName(), JOB_GROUP));
            if (deleted || legacyDeleted) {
                log.info("已清理残留的定时任务调度：{}", task.getTaskName());
            }
        } catch (Exception e) {
            log.warn("清理定时任务调度失败：{}", task.getTaskName(), e);
        }
    }

    /**
     * 注册或更新任务调度
     */
    public void schedule(ScheduledTask task) {
        String keyName = jobKeyName(task.getId());
        JobKey jobKey = JobKey.jobKey(keyName, JOB_GROUP);
        TriggerKey triggerKey = TriggerKey.triggerKey(keyName, JOB_GROUP);
        try {
            if (scheduler.checkExists(jobKey)) {
                scheduler.deleteJob(jobKey);
            }
            // 清理早期按 Bean 名称命名的调度，避免老版本残留任务重复执行
            scheduler.deleteJob(JobKey.jobKey(task.getBeanName(), JOB_GROUP));
            JobDetail jobDetail = JobBuilder.newJob(WechatJobAdapter.class)
                    .withIdentity(jobKey)
                    .withDescription(task.getTaskName())
                    .usingJobData(WechatJobAdapter.TASK_ID_KEY, String.valueOf(task.getId()))
                    .usingJobData(WechatJobAdapter.BEAN_NAME_KEY, task.getBeanName())
                    .usingJobData(WechatJobAdapter.PARAMS_KEY,
                            JSON.toJSONString(task.getParams() == null ? List.of() : task.getParams()))
                    .build();

            Trigger trigger = TriggerBuilder.newTrigger()
                    .withIdentity(triggerKey)
                    .withDescription(task.getTaskName())
                    .withSchedule(CronScheduleBuilder.cronSchedule(task.getCron())
                            .withMisfireHandlingInstructionDoNothing())
                    .build();

            scheduler.scheduleJob(jobDetail, trigger);
            log.info("定时任务已调度：{}，cron={}", task.getTaskName(), task.getCron());
        } catch (Exception e) {
            log.error("调度定时任务失败：{}", task.getTaskName(), e);
            throw new IllegalStateException("调度失败：" + e.getMessage(), e);
        }
    }

    /**
     * 取消任务调度
     */
    public void unschedule(long taskId) {
        String keyName = jobKeyName(taskId);
        try {
            scheduler.deleteJob(JobKey.jobKey(keyName, JOB_GROUP));
            log.info("定时任务已取消调度：{}", keyName);
        } catch (Exception e) {
            log.error("取消定时任务调度失败：{}", keyName, e);
        }
    }

    /**
     * 立即执行一次任务
     */
    public void runNow(ScheduledTask config) throws Exception {
        WechatJobTask task = jobBeans.get(config.getBeanName());
        if (task == null) {
            throw new IllegalArgumentException("任务实现不存在：" + config.getBeanName());
        }
        long taskId = config.getId();
        List<String> params = config.getParams() == null ? List.of() : config.getParams();
        long begin = System.currentTimeMillis();
        String logId = recordExecutionStart(taskId, null, null, "MANUAL-" + UUID.randomUUID(), begin);
        try {
            task.execute(params);
            long cost = System.currentTimeMillis() - begin;
            String message = "手动执行成功，耗时 " + cost + " ms";
            recordExecution(taskId, true, message);
            recordExecutionFinish(logId, true, message, null);
        } catch (Exception e) {
            long cost = System.currentTimeMillis() - begin;
            String message = "手动执行失败：" + e.getMessage() + "，耗时 " + cost + " ms";
            recordExecution(taskId, false, message);
            recordExecutionFinish(logId, false, message, e);
            throw e;
        }
    }

    /**
     * 记录任务最近一次执行结果
     */
    public void recordExecution(long taskId, boolean success, String message) {
        try {
            String time = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss").format(new Date());
            repository.updateExecution(taskId, time, success ? "SUCCESS" : "FAIL", message);
        } catch (Exception e) {
            log.warn("保存定时任务执行结果失败：{}", taskId, e);
        }
    }

    /**
     * 写入一条运行中的执行日志
     *
     * @return 日志 ID，写入失败时返回 null（不影响任务执行）
     */
    public String recordExecutionStart(long taskId, String triggerName, String triggerGroup,
                                       String fireInstanceId, Long fireTime) {
        String jobName = jobKeyName(taskId);
        try {
            return logRepository.insertRunning(QuartzConfiguration.SCHEDULER_NAME, jobName, JOB_GROUP,
                    triggerName, triggerGroup, fireInstanceId, fireTime, System.currentTimeMillis());
        } catch (Exception e) {
            log.warn("创建定时任务执行日志失败：{}", jobName, e);
            return null;
        }
    }

    /**
     * 更新执行日志的结束状态
     */
    public void recordExecutionFinish(String logId, boolean success, String message, Throwable error) {
        if (logId == null) {
            return;
        }
        try {
            logRepository.finish(logId, success ? "SUCCESS" : "FAIL", message,
                    toStackTrace(error), System.currentTimeMillis());
        } catch (Exception e) {
            log.warn("更新定时任务执行日志失败：{}", logId, e);
        }
    }

    private String toStackTrace(Throwable error) {
        if (error == null) {
            return null;
        }
        StringWriter writer = new StringWriter();
        error.printStackTrace(new PrintWriter(writer));
        return writer.toString();
    }

    /**
     * 查询任务下次执行时间
     */
    public String getNextFireTime(long taskId) {
        String keyName = jobKeyName(taskId);
        try {
            Trigger trigger = scheduler.getTrigger(TriggerKey.triggerKey(keyName, JOB_GROUP));
            if (trigger == null || trigger.getNextFireTime() == null) {
                return null;
            }
            return new SimpleDateFormat("yyyy-MM-dd HH:mm:ss").format(trigger.getNextFireTime());
        } catch (Exception e) {
            log.warn("获取定时任务下次执行时间失败：{}", keyName, e);
            return null;
        }
    }

    /**
     * 已扫描到的任务定义
     */
    public Map<String, WechatJob> getJobDefinitions() {
        return Collections.unmodifiableMap(jobDefinitions);
    }

    public WechatJob getJobDefinition(String beanName) {
        return jobDefinitions.get(beanName);
    }
}
