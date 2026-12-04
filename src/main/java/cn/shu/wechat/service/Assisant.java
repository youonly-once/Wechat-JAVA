package cn.shu.wechat.service;

import dev.langchain4j.service.MemoryId;
import dev.langchain4j.service.Result;
import dev.langchain4j.service.UserMessage;
import dev.langchain4j.service.tool.ToolExecution;
//自动模式找不到Please specify either chatModel or streamingChatModel

public interface Assisant {

    /**
     * 返回 Result 以支持工具 returnBehavior=IMMEDIATE：
     * IMMEDIATE 工具的结果直接返回给调用方，不再经 LLM 二次加工
     */
    Result<String> chat(@MemoryId String sessionId, @UserMessage String userMessage);

    /**
     * 提取对话结果文本：
     * - 常规 LLM 回复：content() 即最终回答
     * - IMMEDIATE 工具返回：content() 为 null，真实结果在 toolExecutions 的最后一个工具结果里
     */
    static String extractAnswer(Result<String> result) {
        if (result == null) {
            return null;
        }
        if (result.content() != null) {
            return result.content();
        }
        if (result.toolExecutions() != null && !result.toolExecutions().isEmpty()) {
            ToolExecution last = result.toolExecutions().get(result.toolExecutions().size() - 1);
            return last.result();
        }
        return null;
    }
}
