package cn.shu.wechat.task.schedule;

import lombok.AllArgsConstructor;
import lombok.Getter;

import java.util.List;

/**
 * 定时任务页面展示数据
 *
 * @author 舒新胜
 */
@Getter
@AllArgsConstructor
public class ScheduledTaskView {

    private final long id;

    private final String beanName;

    private final String taskName;

    private final String description;

    private final String cron;

    /**
     * 任务参数值，顺序与注解声明的参数名称一致
     */
    private final List<String> params;

    private final boolean enabled;

    /**
     * 下次执行时间，未启用时为 null
     */
    private final String nextFireTime;

    private final String lastRunTime;

    /**
     * SUCCESS / FAIL
     */
    private final String lastRunStatus;

    private final String lastRunMessage;
}
