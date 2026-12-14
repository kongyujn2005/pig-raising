package com.pigraising.systembase;

import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * 系统基础支撑子系统启动类
 */
@SpringBootApplication
@MapperScan("com.pigraising.systembase.mapper")
public class SystemBaseApplication {

    public static void main(String[] args) {
        SpringApplication.run(SystemBaseApplication.class, args);
    }
}
