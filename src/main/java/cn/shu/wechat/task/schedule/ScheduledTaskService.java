package cn.shu.wechat.task.schedule;

import lombok.extern.log4j.Log4j2;
import org.quartz.CronExpression;
import org.springframework.stereotype.Service;

import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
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
     * 查询可添加的注解任务。
     * 同一个任务可以创建多份配置（参数不同），因此这里始终返回全部任务定义。
     */
    public List<JobOption> listAvailableJobs() {
        return manager.getJobDefinitions().entrySet().stream()
                .map(entry -> new JobOption(entry.getKey(), entry.getValue().name(),
                        entry.getValue().description(), entry.getValue().cron(),
                        JobParamSpec.of(entry.getValue())))
                .sorted(Comparator.comparing(JobOption::getTaskName))
                .toList();
    }

    /**
     * 新增任务配置（同一个任务允许创建多份，参数各自独立）
     */
    public void createTask(String beanName, String cron, String description, boolean enabled,
                           List<String> params) {
        WechatJob definition = manager.getJobDefinition(beanName);
        if (definition == null) {
            throw new IllegalArgumentException("任务不存在，请先在项目中新增带 @WechatJob 注解的实现类");
        }
        String normalizedCron = validateCron(cron);
        List<String> normalizedParams = validateParams(definition, params);
        ScheduledTask task = new ScheduledTask();
        task.setBeanName(beanName);
        task.setTaskName(definition.name());
        task.setDescription(description);
        task.setCron(normalizedCron);
        task.setParams(normalizedParams);
        task.setEnabled(enabled);
        task.setId(repository.insert(task));
        scheduleIfNeeded(task);
    }

    /**
     * 修改任务的 Cron、参数、描述与启停状态
     */
    public void updateTask(long id, String cron, String description, boolean enabled, List<String> params) {
        ScheduledTask task = requireTask(id);
        String normalizedCron = validateCron(cron);
        List<String> normalizedParams = validateParams(manager.getJobDefinition(task.getBeanName()), params);
        repository.updateConfig(id, normalizedCron, description, enabled, normalizedParams);
        ScheduledTask updated = requireTask(id);
        if (updated.isEnabled()) {
            manager.schedule(updated);
        } else {
            manager.unschedule(updated.getId());
        }
        log.info("定时任务已更新：{}，cron={}，enabled={}", task.getTaskName(), normalizedCron, enabled);
    }

    /**
     * 移除任务（不再展示与调度，可通过新建任务重新添加）
     */
    public void deleteTask(long id) {
        ScheduledTask task = requireTask(id);
        repository.markRemoved(id);
        manager.unschedule(task.getId());
        log.info("定时任务已移除：{}", task.getTaskName());
    }

    /**
     * 立即执行一次任务
     */
    public void runTaskNow(long id) throws Exception {
        ScheduledTask task = requireTask(id);
        manager.runNow(task);
    }

    /**
     * 查询任务声明的参数，用于编辑对话框按类型渲染参数控件
     */
    public List<JobParamSpec> getJobParams(String beanName) {
        return JobParamSpec.of(manager.getJobDefinition(beanName));
    }

    /**
     * 分页查询某个任务配置的执行日志，最近的在前
     *
     * @param taskId   任务配置 ID
     * @param page     页码，从 1 开始
     * @param pageSize 每页条数，最大 200
     */
    public ScheduledTaskLogPage listExecutionLogs(long taskId, int page, int pageSize) {
        String jobName = ScheduledTaskManager.jobKeyName(taskId);
        int safePage = Math.max(page, 1);
        int safeSize = Math.min(Math.max(pageSize, 1), 200);
        long total = logRepository.countByJobName(jobName);
        List<ScheduledTaskLog> items = total == 0
                ? List.of()
                : logRepository.findPageByJobName(jobName, safeSize, (safePage - 1) * safeSize);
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

    /**
     * 校验任务参数：数量与注解声明一致，按声明的类型校验必填、数字与可选项
     */
    private List<String> validateParams(WechatJob definition, List<String> params) {
        List<String> values = params == null ? List.of() : params;
        if (definition == null) {
            // 任务实现已从代码中删除时，保留用户已填写的参数
            return values.stream().map(value -> value == null ? "" : value.trim()).toList();
        }
        List<JobParamSpec> specs = JobParamSpec.of(definition);
        List<String> normalized = new ArrayList<>(specs.size());
        for (int i = 0; i < specs.size(); i++) {
            String value = i < values.size() && values.get(i) != null ? values.get(i).trim() : "";
            normalized.add(normalizeValue(specs.get(i), value));
        }
        return normalized;
    }

    /**
     * 按参数类型归一化并校验单个参数值
     */
    private String normalizeValue(JobParamSpec spec, String value) {
        if (spec.type() == JobParamType.SWITCH) {
            return Boolean.parseBoolean(value) ? "true" : "false";
        }
        if (value.isEmpty()) {
            if (spec.required()) {
                throw new IllegalArgumentException("请填写「" + spec.name() + "」");
            }
            return "";
        }
        switch (spec.type()) {
            case NUMBER -> {
                if (!value.matches("-?\\d+(\\.\\d+)?")) {
                    throw new IllegalArgumentException("「" + spec.name() + "」必须是数字");
                }
            }
            case SELECT -> {
                if (!spec.options().isEmpty() && !spec.options().contains(value)) {
                    throw new IllegalArgumentException("「" + spec.name() + "」只能是："
                            + String.join(" / ", spec.options()));
                }
            }
            default -> {
                // TEXT / MULTILINE / CONTACT 不限制格式
            }
        }
        return value;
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
                || contains(task.getBeanName(), keyword)
                || (task.getParams() != null && task.getParams().stream().anyMatch(value -> contains(value, keyword)));
    }

    private boolean contains(String value, String keyword) {
        return value != null && value.toLowerCase(Locale.ROOT).contains(keyword);
    }

    private ScheduledTaskView toView(ScheduledTask task) {
        String nextFireTime = task.isEnabled() ? manager.getNextFireTime(task.getId()) : null;
        return new ScheduledTaskView(task.getId(), task.getBeanName(), task.getTaskName(),
                task.getDescription(), task.getCron(), task.getParams(), task.isEnabled(), nextFireTime,
                task.getLastRunTime(), task.getLastRunStatus(), task.getLastRunMessage());
    }
}
