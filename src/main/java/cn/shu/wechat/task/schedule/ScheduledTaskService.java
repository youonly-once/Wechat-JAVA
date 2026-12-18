package cn.shu.wechat.task.schedule;

import lombok.extern.log4j.Log4j2;
import org.quartz.CronExpression;
import org.springframework.stereotype.Service;

import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.Comparator;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * 定时任务增删改查服务
 *
 * @author 舒新胜
 */
@Log4j2
@Service
public class ScheduledTaskService {

    private final ScheduledTaskRepository repository;
    private final ScheduledTaskLogRepository logRepository;
    private final ScheduledTaskManager manager;

    public ScheduledTaskService(ScheduledTaskRepository repository, ScheduledTaskLogRepository logRepository,
                                ScheduledTaskManager manager) {
        this.repository = repository;
        this.logRepository = logRepository;
        this.manager = manager;
    }

    /**
     * 查询任务列表
     *
     * @param keyword 任务名称、描述或 Bean 名称关键字，可为空
     */
    public List<ScheduledTaskView> listTasks(String keyword) {
        String kw = keyword == null ? "" : keyword.trim().toLowerCase(Locale.ROOT);
        return repository.findAll(false).stream()
                .filter(task -> kw.isEmpty() || matches(task, kw))
                .map(this::toView)
                .toList();
    }

    /**
     * 查询可添加的注解任务（尚未添加或已被移除）
     */
    public List<JobOption> listAvailableJobs() {
        return manager.getJobDefinitions().entrySet().stream()
                .filter(entry -> {
                    ScheduledTask record = repository.findByBeanName(entry.getKey());
                    return record == null || record.isRemoved();
                })
                .map(entry -> new JobOption(entry.getKey(), entry.getValue().name(),
                        entry.getValue().description(), entry.getValue().cron()))
                .sorted(Comparator.comparing(JobOption::getTaskName))
                .toList();
    }

    /**
     * 新增任务（任务逻辑需在项目中通过注解类实现）
     */
    public void createTask(String beanName, String cron, String description, boolean enabled) {
        WechatJob definition = manager.getJobDefinition(beanName);
        if (definition == null) {
            throw new IllegalArgumentException("任务不存在，请先在项目中新增带 @WechatJob 注解的实现类");
        }
        String normalizedCron = validateCron(cron);
        ScheduledTask existing = repository.findByBeanName(beanName);
        if (existing != null && !existing.isRemoved()) {
            throw new IllegalArgumentException("该任务已存在，请直接编辑");
        }
        if (existing != null) {
            repository.restore(existing.getId(), normalizedCron, description, enabled);
            scheduleIfNeeded(repository.findById(existing.getId()));
            return;
        }
        ScheduledTask task = new ScheduledTask();
        task.setBeanName(beanName);
        task.setTaskName(definition.name());
        task.setDescription(description);
        task.setCron(normalizedCron);
        task.setEnabled(enabled);
        repository.insert(task);
        scheduleIfNeeded(repository.findByBeanName(beanName));
    }

    /**
     * 修改任务的 Cron、描述与启停状态
     */
    public void updateTask(long id, String cron, String description, boolean enabled) {
        ScheduledTask task = requireTask(id);
        String normalizedCron = validateCron(cron);
        repository.updateConfig(id, normalizedCron, description, enabled);
        ScheduledTask updated = requireTask(id);
        if (updated.isEnabled()) {
            manager.schedule(updated);
        } else {
            manager.unschedule(updated.getBeanName());
        }
        log.info("定时任务已更新：{}，cron={}，enabled={}", task.getTaskName(), normalizedCron, enabled);
    }

    /**
     * 移除任务（不再展示与调度，可通过新建任务重新添加）
     */
    public void deleteTask(long id) {
        ScheduledTask task = requireTask(id);
        repository.markRemoved(id);
        manager.unschedule(task.getBeanName());
        log.info("定时任务已移除：{}", task.getTaskName());
    }

    /**
     * 立即执行一次任务
     */
    public void runTaskNow(long id) throws Exception {
        ScheduledTask task = requireTask(id);
        manager.runNow(task.getBeanName());
    }

    /**
     * 分页查询任务执行日志，最近的在前
     *
     * @param beanName 任务 Bean 名称
     * @param page     页码，从 1 开始
     * @param pageSize 每页条数，最大 200
     */
    public ScheduledTaskLogPage listExecutionLogs(String beanName, int page, int pageSize) {
        int safePage = Math.max(page, 1);
        int safeSize = Math.min(Math.max(pageSize, 1), 200);
        long total = logRepository.countByJobName(beanName);
        List<ScheduledTaskLog> items = total == 0
                ? List.of()
                : logRepository.findPageByJobName(beanName, safeSize, (safePage - 1) * safeSize);
        return new ScheduledTaskLogPage(items, total, safePage, safeSize);
    }

    /**
     * 校验 Cron 表达式，返回去除首尾空格后的表达式
     */
    public String validateCron(String cron) {
        if (cron == null || cron.trim().isEmpty()) {
            throw new IllegalArgumentException("Cron 表达式不能为空");
        }
        String normalized = cron.trim();
        if (!CronExpression.isValidExpression(normalized)) {
            throw new IllegalArgumentException("Cron 表达式不合法，格式为：秒 分 时 日 月 周");
        }
        return normalized;
    }

    /**
     * 预览 Cron 表达式下次执行时间，不合法时返回 null
     */
    public String previewNextFireTime(String cron) {
        if (cron == null || !CronExpression.isValidExpression(cron.trim())) {
            return null;
        }
        try {
            Date next = new CronExpression(cron.trim()).getNextValidTimeAfter(new Date());
            return next == null ? null : new SimpleDateFormat("yyyy-MM-dd HH:mm:ss").format(next);
        } catch (ParseException e) {
            return null;
        }
    }

    private void scheduleIfNeeded(ScheduledTask task) {
        if (task != null && task.isEnabled()) {
            manager.schedule(task);
        }
    }

    private ScheduledTask requireTask(long id) {
        ScheduledTask task = repository.findById(id);
        if (task == null || task.isRemoved()) {
            throw new IllegalArgumentException("任务不存在或已被移除");
        }
        return task;
    }

    private boolean matches(ScheduledTask task, String keyword) {
        return contains(task.getTaskName(), keyword)
                || contains(task.getDescription(), keyword)
                || contains(task.getBeanName(), keyword);
    }

    private boolean contains(String value, String keyword) {
        return value != null && value.toLowerCase(Locale.ROOT).contains(keyword);
    }

    private ScheduledTaskView toView(ScheduledTask task) {
        String nextFireTime = task.isEnabled() ? manager.getNextFireTime(task.getBeanName()) : null;
        return new ScheduledTaskView(task.getId(), task.getBeanName(), task.getTaskName(),
                task.getDescription(), task.getCron(), task.isEnabled(), nextFireTime,
                task.getLastRunTime(), task.getLastRunStatus(), task.getLastRunMessage());
    }
}
