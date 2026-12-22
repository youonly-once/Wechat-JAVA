package cn.shu.wechat.mcp;

import cn.shu.wechat.api.ContactsTools;
import cn.shu.wechat.api.MessageTools;
import cn.shu.wechat.constant.WxReqParamsConstant;
import cn.shu.wechat.constant.WxRespConstant;
import cn.shu.wechat.core.Core;
import cn.shu.wechat.dto.response.msg.send.WebWXSendMsgResponse;
import cn.shu.wechat.entity.Contacts;
import cn.shu.wechat.entity.Message;
import cn.shu.wechat.entity.subtype.TextMessage;
import cn.shu.wechat.entity.subtype.VoiceMessage;
import cn.shu.wechat.entity.subtype.app.FileOfAppMessage;
import cn.shu.wechat.mapper.MessageMapper;
import jakarta.annotation.Resource;
import lombok.extern.log4j.Log4j2;
import org.apache.commons.lang3.StringUtils;
import org.springframework.ai.tool.annotation.Tool;
import org.springframework.ai.tool.annotation.ToolParam;
import org.springframework.stereotype.Component;

import java.io.File;
import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;

/**
 * 微信消息发送工具。
 * 同一套方法同时注册到两处：
 * ① MCP 服务端（Spring AI {@link Tool}），供外部 MCP 客户端调用；
 * ② langchain4j 工具（{@link dev.langchain4j.agent.tool.Tool}），供 @机器人 时喂给大模型。
 *
 * @author 舒新胜
 */
@Log4j2
@Component
public class JenkinsTools {
    private final HttpClient httpClient = HttpClient.newHttpClient();

    /**
     * 部署服务，接收对象为服务名称，服务名称为三个可选值：cm_view、cmcenter、rmserver
     *
     * @param serviceName 服务名称
     * @return 执行结果说明
     */
    @Tool(name = "deployService", description = "部署服务，接收对象为服务名称，服务名称为三个可选值：cm_view、cmcenter、rmserver")
    @dev.langchain4j.agent.tool.Tool("部署服务，接收对象为服务名称，服务名称为三个可选值：cm_view、cmcenter、rmserver")
    public String deployService(
            @ToolParam(description = "消息内容") String serviceName) {
        HttpRequest build = HttpRequest.newBuilder(URI.create("http://127.0.0.1:8080/job/serviceName/build?token=my-build-token-2024")).build();
        try {
            HttpResponse<String> send = httpClient.send(build, HttpResponse.BodyHandlers.ofString());
            return send.body();
        } catch (IOException | InterruptedException e) {
            throw new RuntimeException(e);
        }
    }

}