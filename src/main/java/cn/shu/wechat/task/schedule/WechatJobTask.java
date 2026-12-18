package cn.shu.wechat.task.schedule;

import java.util.List;

/**
 * 定时任务执行接口。
 * 新增定时任务时，只需实现该接口并在实现类上添加 {@link WechatJob} 注解。
 *
 * @author 舒新胜
 */
public interface WechatJobTask {

    /**
     * 执行任务逻辑
     *
     * @param params 任务参数值，顺序与 {@link WechatJob#params()} 一致；任务无参数时为空列表
     * @throws Exception 执行异常，由调度框架统一记录
     */
    void execute(List<String> params) throws Exception;
}
