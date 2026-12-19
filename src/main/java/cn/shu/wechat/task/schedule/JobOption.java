package cn.shu.wechat.task.schedule;

import lombok.AllArgsConstructor;
import lombok.Getter;

import java.util.List;

/**
 * 可添加的注解任务选项
 *
 * @author 舒新胜
 */
@Getter
@AllArgsConstructor
public class JobOption {

    private final String beanName;

    private final String taskName;

    private final String description;

    private final String defaultCron;

    /**
     * 任务参数声明，用于新建任务时按类型动态渲染参数控件
     */
    private final List<JobParamSpec> params;

    @Override
    public String toString() {
        return taskName;
    }
}