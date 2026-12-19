package cn.shu.wechat.task.schedule;

/**
 * 任务参数类型。
 * 新建 / 编辑对话框按类型渲染不同的输入控件，保存时按类型校验，
 * 因此新增任务只需要声明参数，不需要为任务单独编写界面。
 *
 * @author 舒新胜
 */
public enum JobParamType {

    /**
     * 单行文本
     */
    TEXT,

    /**
     * 多行文本
     */
    MULTILINE,

    /**
     * 数字（整数或小数）
     */
    NUMBER,

    /**
     * 开关，保存为 true / false
     */
    SWITCH,

    /**
     * 下拉单选，取值范围由 {@code options} 声明
     */
    SELECT,

    /**
     * 联系人备注名，单行文本，界面提示可从通讯录填写
     */
    CONTACT
}