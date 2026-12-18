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
     * 任务参数名称，用于新建任务时动态渲染参数输入框
     */
    private final List<String> paramLabels;

    @Override
    public String toString() {
        return taskName;
    }
}
