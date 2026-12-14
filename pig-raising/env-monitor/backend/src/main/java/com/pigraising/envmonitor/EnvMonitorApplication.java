package com.pigraising.envmonitor;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * 环境感知与数据采集子系统后端启动类（正式版）。
 *
 * <p>负责模块：传感器通信对接、环境数据采集、数据清洗过滤、
 * 实时数据展示、阈值参数配置、阈值模板管理、历史数据存储。</p>
 *
 * <p>端口 8101，接口统一 /api 前缀，数据来源 MySQL 库 env_monitor。</p>
 */
@SpringBootApplication
public class EnvMonitorApplication {

    public static void main(String[] args) {
        SpringApplication.run(EnvMonitorApplication.class, args);
    }
}
