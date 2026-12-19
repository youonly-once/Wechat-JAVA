package cn.shu.wechat.task.schedule;

import java.util.Arrays;
import java.util.List;

/**
 * 任务参数声明（由 {@link WechatJob.JobParam} 转换而来）。
 * 通用的新建 / 编辑对话框只依赖本声明渲染控件与校验，任务数量再多也复用同一套界面。
 *
 * @param name         参数名称，同时作为界面上的字段标签
 * @param type         控件类型
 * @param required     是否必填（SWITCH 类型忽略）
 * @param description  参数说明，展示在输入框下方
 * @param defaultValue 默认值，新建任务时预填
 * @param options      SELECT 类型的可选项
 * @author 舒新胜
 */
public record JobParamSpec(String name, JobParamType type, boolean required,
                           String description, String defaultValue, List<String> options) {

    public static JobParamSpec of(WechatJob.JobParam param) {
        return new JobParamSpec(param.name(), param.type(), param.required(), param.description(),
                param.defaultValue(), List.of(param.options()));
    }

    /**
     * 读取任务声明的全部参数，任务实现不存在时返回空列表
     */
    public static List<JobParamSpec> of(WechatJob definition) {
        return definition == null ? List.of()
                : Arrays.stream(definition.params()).map(JobParamSpec::of).toList();
    }

    /**
     * 是否有参数说明
     */
    public boolean hasDescription() {
        return description != null && !description.isBlank();
    }
}