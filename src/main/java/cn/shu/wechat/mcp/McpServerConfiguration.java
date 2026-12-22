package cn.shu.wechat.mcp;

import org.springframework.ai.tool.ToolCallbackProvider;
import org.springframework.ai.tool.method.MethodToolCallbackProvider;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * MCP 服务端配置。
 * 声明 {@link ToolCallbackProvider} 后，spring-ai 会把其中的工具注册到 MCP 服务端，
 * 外部 MCP 客户端即可通过 SSE 地址调用这些微信消息发送工具。
 *
 * @author 舒新胜
 */
@Configuration
public class McpServerConfiguration {

    @Bean
    public ToolCallbackProvider wechatMessageToolCallbackProvider(WechatMessageTools wechatMessageTools) {
        return MethodToolCallbackProvider.builder()
                .toolObjects(wechatMessageTools)
                .build();
    }

    @Bean
    public ToolCallbackProvider jenkinsToolsCallbackProvider(JenkinsTools jenkinsTools) {
        return MethodToolCallbackProvider.builder()
                .toolObjects(jenkinsTools)
                .build();
    }
}