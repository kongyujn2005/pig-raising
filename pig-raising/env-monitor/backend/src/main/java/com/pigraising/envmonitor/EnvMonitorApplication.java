package com.pigraising.envmonitor;

import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * 环境感知与数据采集子系统启动类
 */
@SpringBootApplication
@MapperScan("com.pigraising.envmonitor.mapper")
public class EnvMonitorApplication {

    public static void main(String[] args) {
        SpringApplication.run(EnvMonitorApplication.class, args);
    }
}
