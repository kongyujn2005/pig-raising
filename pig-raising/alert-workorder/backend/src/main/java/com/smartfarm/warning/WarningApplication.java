package com.smartfarm.warning;

import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

/**
 * 智慧养殖环境监控与预警系统 - 预警告警与工单处置子系统
 */
@SpringBootApplication
@MapperScan("com.smartfarm.warning.mapper")
@EnableScheduling
public class WarningApplication {

    public static void main(String[] args) {
        SpringApplication.run(WarningApplication.class, args);
    }
}
