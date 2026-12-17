package com.family.heritage.config;

import com.fasterxml.jackson.databind.ser.std.ToStringSerializer;
import org.springframework.boot.autoconfigure.jackson.Jackson2ObjectMapperBuilderCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Jackson 序列化配置
 *
 * 主键已切换为雪花算法（19 位 Long），超出 JavaScript Number 安全整数范围（2^53），
 * 前端按 number 解析会丢失精度。因此全局将 Long 序列化为字符串返回，
 * 前端统一按字符串处理 id；请求方向 Jackson 可自动把字符串反序列化为 Long，无需转换。
 */
@Configuration
public class JacksonConfig {

    @Bean
    public Jackson2ObjectMapperBuilderCustomizer longToStringCustomizer() {
        return builder -> builder
                .serializerByType(Long.class, ToStringSerializer.instance)
                .serializerByType(Long.TYPE, ToStringSerializer.instance);
    }
}
