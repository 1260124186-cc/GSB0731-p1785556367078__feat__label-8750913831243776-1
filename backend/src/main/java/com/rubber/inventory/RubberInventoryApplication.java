package com.rubber.inventory;

import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

/**
 * 橡胶出入库管理系统启动类
 */
@SpringBootApplication
@MapperScan("com.rubber.inventory.mapper")
@EnableScheduling
public class RubberInventoryApplication {

    public static void main(String[] args) {
        SpringApplication.run(RubberInventoryApplication.class, args);
        System.out.println("===========================================");
        System.out.println("  橡胶出入库管理系统启动成功！");
        System.out.println("  访问地址: http://localhost:8080/api");
        System.out.println("===========================================");
    }
}
