package com.family.heritage.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * API 文档（knife4j 中文 UI，访问路径 /api/doc.html）
 */
@Configuration
public class Knife4jConfig {

    @Bean
    public OpenAPI openAPI() {
        return new OpenAPI().info(new Info()
                .title("家族传承平台 API")
                .description("Web 端与后期小程序共用同一套 /api/v1 接口")
                .version("v1"));
    }
}
