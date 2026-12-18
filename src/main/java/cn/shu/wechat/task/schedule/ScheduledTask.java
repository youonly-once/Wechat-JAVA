package cn.shu.wechat.task.schedule;

import lombok.Data;

import java.util.List;

/**
 * 定时任务配置实体，对应表 scheduled_task
 *
 * @author 舒新胜
 */
@Data
public class ScheduledTask {

    private Long id;

    /**
     * Spring Bean 名称，与注解任务一一对应
     */
    private String beanName;

    /**
     * 任务名称，来源于注解声明
     */
    private String taskName;

    /**
     * 任务描述
     */
    private String description;

    /**
     * Cron 表达式：秒 分 时 日 月 周
     */
    private String cron;

    /**
     * 任务参数值，顺序与注解 {@code @WechatJob#params()} 一致
     */
    private List<String> params;

    /**
     * 是否启用调度
     */
    private boolean enabled;

    /**
     * 是否已被移除（移除后不再展示和调度，可通过新建任务恢复）
     */
    private boolean removed;

    /**
     * 上次执行时间
     */
    private String lastRunTime;

    /**
     * 上次执行结果：SUCCESS / FAIL
     */
    private String lastRunStatus;

    /**
     * 上次执行结果说明
     */
    private String lastRunMessage;

    private String createdAt;

    private String updatedAt;
}
