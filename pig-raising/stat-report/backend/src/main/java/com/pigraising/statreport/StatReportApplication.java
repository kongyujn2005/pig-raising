package com.pigraising.statreport;

import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

/**
 * 数据统计与报表分析子系统后端启动类。
 *
 * 端口 8105，接口前缀 /api，数据库 stat_report（见 pig-raising/docs/端口分配表.md）。
 * 报表任务采用定时推进进度的方式模拟异步生成，因此开启定时任务。
 */
@SpringBootApplication
@MapperScan("com.pigraising.statreport.mapper")
@EnableScheduling
public class StatReportApplication {

    public static void main(String[] args) {
        SpringApplication.run(StatReportApplication.class, args);
    }
}
