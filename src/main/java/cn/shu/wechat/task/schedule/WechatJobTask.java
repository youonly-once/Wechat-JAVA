package cn.shu.wechat.task.schedule;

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
     * @throws Exception 执行异常，由调度框架统一记录
     */
    void execute() throws Exception;
}
