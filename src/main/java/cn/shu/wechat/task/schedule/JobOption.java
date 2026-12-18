package cn.shu.wechat.task.schedule;

import lombok.AllArgsConstructor;
import lombok.Getter;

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

    @Override
    public String toString() {
        return taskName;
    }
}
