package cn.shu.wechat.utils;

import cn.shu.wechat.service.Assisant;
import cn.shu.wechat.service.FunctionCallingService;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import dev.langchain4j.exception.RateLimitException;
import dev.langchain4j.memory.chat.ChatMemoryProvider;
import dev.langchain4j.memory.chat.MessageWindowChatMemory;
import dev.langchain4j.model.chat.ChatModel;
import dev.langchain4j.model.openai.OpenAiChatModel;
import dev.langchain4j.service.AiServices;
import dev.langchain4j.service.Result;
import dev.langchain4j.store.memory.chat.ChatMemoryStore;
import dev.langchain4j.store.memory.chat.InMemoryChatMemoryStore;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 阿里云百炼文本模型调用。
 * 模型按降级顺序依次尝试，触发限流或额度限制（HTTP 429）时自动切换下一个模型。
 */
@Slf4j
@Component
public class Qwen {

    private static final String DASHSCOPE_BASE_URL = "https://%s.cn-beijing.maas.aliyuncs.com/compatible-mode/v1";

    /**
     * 百炼“查询模型列表”接口，%s 为业务空间 ID（WorkspaceId）
     */
    private static final String MODELS_API_URL = "https://%s.cn-beijing.maas.aliyuncs.com/api/v1/models";

    private static final ObjectMapper OBJECT_MAPPER = new ObjectMapper();

    /**
     * 动态查询不可用时的默认降级顺序（能力从强到弱）
     */
    private static final List<String> DEFAULT_TEXT_MODELS =
            List.of("qwen3-max-preview", "qwen-max", "qwen-plus", "qwen-turbo");

    @Resource
    private FunctionCallingService functionCallingService;

    @Resource
    private ChatMemoryProvider chatMemoryProvider;

   @Bean
    public ChatMemoryStore chatMemoryStore() {
        return new InMemoryChatMemoryStore();
    }

    @Bean
    public ChatMemoryProvider chatMemoryProvider(ChatMemoryStore store) {
        return (sessionId) -> MessageWindowChatMemory.builder().chatMemoryStore(store).maxMessages(20).id(sessionId).build();
    }
    @Value("${aliyun.bailian.workspace-id}")
    private String workspaceId;

    @Value("${aliyun.bailian.apikey}")
    private String apiKey;

    /**
     * 降级顺序配置，逗号分隔，配置后优先生效
     */
    @Value("${aliyun.bailian.text-models:}")
    private String configuredTextModels;

    @Value("${aliyun.bailian.chat-timeout:300000}")
    private long chatTimeoutMillis;

    @Resource
    private Assisant assisant;

    /**
     * 模型名 -> Assisant 代理缓存，同一模型只构建一次
     */
    private final Map<String, Assisant> assistantCache = new ConcurrentHashMap<>();

    /**
     * 有序文本模型列表，首次调用时确定并缓存
     */
    private volatile List<String> textModels;

    public Assisant assistant(String modelName) {
        return assistantCache.computeIfAbsent(modelName, name -> AiServices.builder(Assisant.class)
                .chatModel(createQwenModel(name))
                .tools(functionCallingService)
                .chatMemoryProvider(chatMemoryProvider)
                .build());
    }

    @Bean
    public Assisant assistant(@Qualifier("testModel") ChatModel model) {
        return  AiServices.builder(Assisant.class)
                .chatModel(model)
                .tools(functionCallingService)
                .chatMemoryProvider(chatMemoryProvider)
                .build();
    }

    @Bean
    @Qualifier("testModel")
    public ChatModel testModel(@Value("${aliyun.bailian.workspace-id}") String workspaceId) {
        return buildChatModel(
                "https://dashscope.aliyuncs.com/compatible-mode/v1",
                "sk-98220bde55ee41b091cbe5ee20db520c",
                "deepseek-v4.1-flash");
    }

    private ChatModel createQwenModel(String modelName) {
        return buildChatModel(DASHSCOPE_BASE_URL, apiKey, modelName);
    }

    /**
     * 统一构建 OpenAiChatModel：显式指定 JDK HttpClient（SunJSSE 上下文 + 直连），
     * 绕开被污染的全局默认 SSLContext，避免 Connection reset
     */
    private ChatModel buildChatModel(String baseUrl, String modelApiKey, String modelName) {
        return OpenAiChatModel.builder()
                .baseUrl(baseUrl)
                .apiKey(modelApiKey)
                .modelName(modelName)
                .timeout(Duration.ofMillis(300000))
                // 429 由外层降级逻辑处理，模型内部不重试，保证快速切换
                .maxRetries(0)
                .build();
    }




    /**
     * 按降级顺序调用文本模型，遇到 429（限流/额度限制）切换下一个
     */
    public String chat(String fromUserName, String toUserName, String question) {
        List<String> models = textModels();
        RateLimitException lastException = null;
        for (String model : models) {
            try {
                FunctionCallingService.setUserName(toUserName);
                Result<String> chat = assisant.chat(fromUserName, question);
                String answer = Assisant.extractAnswer(chat);
                if (answer != null) {
                    return answer;
                }
                log.warn("百炼模型 {} 返回空结果，切换下一个模型", model);
            } catch (RateLimitException e) {
                lastException = e;
                log.warn("百炼模型 {} 触发限流或额度限制(429)，切换下一个模型: {}", model, e.getMessage());
            } finally {
                FunctionCallingService.clearUserName();
            }
        }
        throw new IllegalStateException("全部文本模型均触发限流或额度限制: " + models, lastException);
    }

    /**
     * 有序文本模型列表：yml 配置优先，其次百炼接口动态查询，最后内置默认列表
     */
    private List<String> textModels() {
        List<String> result = textModels;
        if (result == null || result.isEmpty()) {
            synchronized (this) {
                result = textModels;
                if (result == null || result.isEmpty()) {
                    result = loadTextModels();
                    textModels = result;
                }
            }
        }
        return result;
    }

    private List<String> loadTextModels() {
        List<String> configured = parseConfiguredModels();
        if (!configured.isEmpty()) {
            log.info("使用配置的百炼文本模型降级顺序: {}", configured);
            return configured;
        }
        try {
            List<String> queried = queryTextModels();
            if (!queried.isEmpty()) {
                log.info("百炼接口查询到 {} 个文本生成模型，动态降级顺序: {}", queried.size(), queried);
                return queried;
            }
        } catch (Exception e) {
            log.warn("百炼模型列表接口查询失败，使用默认降级顺序", e);
        }
        return DEFAULT_TEXT_MODELS;
    }



    private List<String> parseConfiguredModels() {
        if (configuredTextModels == null || configuredTextModels.isBlank()) {
            return List.of();
        }
        return Arrays.stream(configuredTextModels.split(","))
                .map(String::trim)
                .filter(name -> !name.isEmpty())
                .toList();
    }

    public static void main(String[] args) {
        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(String.format(MODELS_API_URL, "llm-s5hs5unsdba8f9i3")
                        + "?capabilities=TG&page_no=" + 1 + "&page_size=100&language=zh-CN"))
                .header("Authorization", "Bearer " + "sk-98220bde55ee41b091cbe5ee20db520c")
                .timeout(Duration.ofSeconds(30))
                .GET()
                .build();
        try (HttpClient client = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(10))
                .build()) {
            HttpResponse<String> response = client.send(request, HttpResponse.BodyHandlers.ofString());
            JsonNode body = OBJECT_MAPPER.readTree(response.body());
            System.out.println(body);
        } catch (IOException | InterruptedException e) {
            throw new RuntimeException(e);
        }
    }


    /**
     * 调用百炼“查询模型列表”接口（capabilities=TG 筛选文本生成），分页返回全部模型 ID
     */
    private List<String> queryTextModels() throws Exception {
        if (workspaceId == null || workspaceId.isBlank()) {
            throw new IllegalStateException("未配置百炼业务空间 ID (aliyun.bailian.workspace-id)");
        }
        if (apiKey == null || apiKey.isBlank()) {
            throw new IllegalStateException("未配置百炼 API Key (aliyun.bailian.apikey)");
        }
        try (HttpClient client = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(10))
                .build()) {
            List<String> models = new ArrayList<>();
            int pageNo = 1;
            while (true) {
                HttpRequest request = HttpRequest.newBuilder()
                        .uri(URI.create(String.format(MODELS_API_URL, workspaceId)
                                + "?capabilities=TG&page_no=" + pageNo + "&page_size=100&language=zh-CN"))
                        .header("Authorization", "Bearer " + apiKey)
                        .timeout(Duration.ofSeconds(30))
                        .GET()
                        .build();
                HttpResponse<String> response = client.send(request, HttpResponse.BodyHandlers.ofString());
                JsonNode body = OBJECT_MAPPER.readTree(response.body());
                if (!body.path("success").asBoolean(false)) {
                    throw new IllegalStateException("百炼接口返回失败: "
                            + body.path("message").asText(response.body()));
                }
                JsonNode output = body.path("output");
                for (JsonNode modelNode : output.path("models")) {
                    String modelId = modelNode.path("model").asText();
                    if (!modelId.isBlank()) {
                        models.add(modelId);
                    }
                }
                if (models.size() >= output.path("total").asInt() || pageNo >= 20) {
                    break;
                }
                pageNo++;
            }
            return models;
        }
    }
}
