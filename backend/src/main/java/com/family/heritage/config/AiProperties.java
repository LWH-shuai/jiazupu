package com.family.heritage.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

/**
 * AI 能力配置（LLM 人物小传/家族问答 + ASR 音频转写）
 * 密钥一律环境变量注入，禁止明文入库
 */
@Data
@Component
@ConfigurationProperties(prefix = "ai")
public class AiProperties {

    private final Llm llm = new Llm();
    private final Asr asr = new Asr();

    @Data
    public static class Llm {
        /** OpenAI 兼容接口地址（默认智谱，可切 DashScope 等） */
        private String baseUrl = "https://open.bigmodel.cn/api/paas/v4";
        private String model = "glm-4-flash";
        private String apiKey = "";
        private int timeoutSeconds = 90;
        /** 每用户每日 LLM 调用上限（保护免费额度） */
        private int dailyLimitPerUser = 20;
    }

    @Data
    public static class Asr {
        /** 总开关（月免费额度耗尽时可整体关闭） */
        private boolean enabled = true;
        private String secretId = "";
        private String secretKey = "";
        private String region = "ap-guangzhou";
        private String engineType = "16k_zh";
        /** 每用户每日转写上限 */
        private int dailyLimitPerUser = 5;
    }
}
