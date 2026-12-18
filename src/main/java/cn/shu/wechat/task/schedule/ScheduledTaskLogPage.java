package cn.shu.wechat.task.schedule;

import lombok.AllArgsConstructor;
import lombok.Getter;

import java.util.List;

/**
 * 定时任务执行日志分页结果
 *
 * @author 舒新胜
 */
@Getter
@AllArgsConstructor
public class ScheduledTaskLogPage {

    private final List<ScheduledTaskLog> items;

    private final long total;

    private final int page;

    private final int pageSize;
}