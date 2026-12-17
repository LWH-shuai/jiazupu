package com.family.heritage;

import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.autoconfigure.security.servlet.UserDetailsServiceAutoConfiguration;

/**
 * 家族传承平台后端入口
 */
@SpringBootApplication(exclude = UserDetailsServiceAutoConfiguration.class)
@MapperScan("com.family.heritage.dao")
public class FamilyHeritageApplication {

    public static void main(String[] args) {
        SpringApplication.run(FamilyHeritageApplication.class, args);
    }
}
