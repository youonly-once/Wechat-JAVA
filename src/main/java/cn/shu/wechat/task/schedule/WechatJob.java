package cn.shu.wechat.task.schedule;

import org.springframework.stereotype.Component;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * 定时任务声明注解。
 * 在项目中新增一个实现 {@link WechatJobTask} 的类，并在类上添加该注解，
 * 启动后会被自动扫描并纳入定时任务管理页面。
 *
 * @author 舒新胜
 */
@Target(ElementType.TYPE)
@Retention(RetentionPolicy.RUNTIME)
@Documented
@Component
public @interface WechatJob {

    /**
     * 任务名称，展示在定时任务页面
     */
    String name();

    /**
     * 任务描述
     */
    String description() default "";

    /**
     * 默认 Cron 表达式，格式：秒 分 时 日 月 周
     */
    String cron();

    /**
     * 任务参数名称，数量与顺序须与 {@link WechatJobTask#execute(java.util.List)} 中的参数一致。
     * 每个任务配置（scheduled_task 的一行）都可以填写各自的参数值；不需要参数时留空。
     */
    String[] params() default {};
}
