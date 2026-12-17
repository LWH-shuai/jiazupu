package com.family.heritage.ai;

import com.family.heritage.common.ResultCode;
import com.family.heritage.config.AiProperties;
import com.family.heritage.exception.BizException;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;

/**
 * LLM 客户端（OpenAI 兼容协议，JDK HttpClient 实现，零额外依赖）
 * 默认智谱 GLM-4-Flash；通过 ai.llm.base-url/model 可切 DashScope 等兼容服务
 */
@Slf4j
@Component
public class LlmClient {

    private final AiProperties props;
    private final HttpClient http;
    private final ObjectMapper mapper = new ObjectMapper();

    public LlmClient(AiProperties props) {
        this.props = props;
        this.http = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(10))
                .build();
    }

    public record ChatMessage(String role, String content) {}

    /** 同步对话，返回 assistant 文本 */
    public String chat(List<ChatMessage> messages) {
        AiProperties.Llm cfg = props.getLlm();
        requireApiKey();
        HttpRequest request = buildRequest(cfg, Map.of(
                "model", cfg.getModel(),
                "messages", messages,
                "stream", false))
                .timeout(Duration.ofSeconds(cfg.getTimeoutSeconds()))
                .build();
        try {
            HttpResponse<String> resp = http.send(request, HttpResponse.BodyHandlers.ofString());
            if (resp.statusCode() != 200) {
                log.warn("LLM 调用失败: status={}, body={}", resp.statusCode(),
                        resp.body() == null ? "" : resp.body().substring(0, Math.min(300, resp.body().length())));
                throw aiError(resp.statusCode());
            }
            return mapper.readTree(resp.body()).path("choices").path(0).path("message").path("content").asText("");
        } catch (java.io.IOException e) {
            log.error("LLM 同步调用连接失败", e);
            throw new BizException(ResultCode.SERVER_ERROR, "AI 服务连接失败，请稍后再试");
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new BizException(ResultCode.SERVER_ERROR, "AI 调用被中断");
        }
    }

    /**
     * 流式对话（SSE 逐 token）。
     * onDelta 逐段回调；正常结束回调 onDone；异常回调 onError（onDone/onError 至多触发其一）。
     * onDelta 内抛出异常可提前终止流（如客户端已断开）。
     */
    public void chatStream(List<ChatMessage> messages, Consumer<String> onDelta, Runnable onDone,
                           Consumer<Throwable> onError) {
        AiProperties.Llm cfg = props.getLlm();
        requireApiKey();
        HttpRequest request = buildRequest(cfg, Map.of(
                "model", cfg.getModel(),
                "messages", messages,
                "stream", true))
                // 流式整体安全上限（超时会走 onError）
                .timeout(Duration.ofSeconds(cfg.getTimeoutSeconds() * 2L))
                .build();
        http.sendAsync(request, HttpResponse.BodyHandlers.ofLines())
                .thenAccept(resp -> {
                    if (resp.statusCode() != 200) {
                        String first = resp.body().findFirst().map(s -> s.length() > 300 ? s.substring(0, 300) : s)
                                .orElse("");
                        log.warn("LLM 流式调用失败: status={}, body={}", resp.statusCode(), first);
                        onError.accept(aiError(resp.statusCode()));
                        return;
                    }
                    try {
                        Iterator<String> lines = resp.body().iterator();
                        while (lines.hasNext()) {
                            String line = lines.next();
                            if (line == null || !line.startsWith("data:")) {
                                continue;
                            }
                            String payload = line.substring(5).trim();
                            if ("[DONE]".equals(payload)) {
                                break;
                            }
                            String piece = mapper.readTree(payload)
                                    .path("choices").path(0).path("delta").path("content").asText("");
                            if (!piece.isEmpty()) {
                                onDelta.accept(piece);
                            }
                        }
                        onDone.run();
                    } catch (Throwable t) {
                        onError.accept(t);
                    }
                })
                .exceptionally(ex -> {
                    onError.accept(ex);
                    return null;
                });
    }

    private HttpRequest.Builder buildRequest(AiProperties.Llm cfg, Map<String, Object> body) {
        String json;
        try {
            json = mapper.writeValueAsString(body);
        } catch (java.io.IOException e) {
            throw new BizException(ResultCode.SERVER_ERROR, "AI 请求构建失败");
        }
        String base = cfg.getBaseUrl() == null ? "" : cfg.getBaseUrl().replaceAll("/+$", "");
        return HttpRequest.newBuilder()
                .uri(URI.create(base + "/chat/completions"))
                .header("Content-Type", "application/json")
                .header("Authorization", "Bearer " + cfg.getApiKey())
                .POST(HttpRequest.BodyPublishers.ofString(json, StandardCharsets.UTF_8));
    }

    private void requireApiKey() {
        if (!StringUtils.hasText(props.getLlm().getApiKey())) {
            throw new BizException(ResultCode.PARAM_ERROR, "AI 服务未配置，请设置环境变量 AI_LLM_API_KEY");
        }
    }

    private BizException aiError(int status) {
        return switch (status) {
            case 401 -> new BizException(ResultCode.PARAM_ERROR, "AI 服务密钥无效，请检查 AI_LLM_API_KEY 配置");
            case 429 -> new BizException(ResultCode.PARAM_ERROR, "AI 调用频率超限，请稍后再试");
            default -> new BizException(ResultCode.SERVER_ERROR, "AI 服务调用失败（" + status + "）");
        };
    }
}
