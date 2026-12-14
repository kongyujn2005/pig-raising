package com.pigraising.alertworkorder;

import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * 预警告警与工单处置子系统启动类
 */
@SpringBootApplication
@MapperScan("com.pigraising.alertworkorder.mapper")
public class AlertWorkorderApplication {

    public static void main(String[] args) {
        SpringApplication.run(AlertWorkorderApplication.class, args);
    }
}
