package cn.shu.wechat.task.schedule;

import lombok.Data;

/**
 * 定时任务执行日志，对应表 QUARTZ_JOB_LOG。
 * 每次触发先写入 RUNNING，执行结束后更新为 SUCCESS / FAIL。
 *
 * @author 舒新胜
 */
@Data
public class ScheduledTaskLog {

    private String id;

    private String schedName;

    /**
     * 任务 Bean 名称
     */
    private String jobName;

    private String jobGroup;

    /**
     * 手动执行时为空
     */
    private String triggerName;

    private String triggerGroup;

    /**
     * Quartz 触发实例 ID，手动执行时为 MANUAL-xxx
     */
    private String fireInstanceId;

    /**
     * 计划触发时间（毫秒）
     */
    private Long fireTime;

    private Long startTime;

    private Long endTime;

    private Long duration;

    /**
     * RUNNING / SUCCESS / FAIL
     */
    private String executeStatus;

    private String resultMsg;

    private String exceptionMsg;

    private Long createTime;
}