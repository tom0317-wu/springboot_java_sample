package com.example.worldapi;

import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * Spring Boot 啟動類別。
 * <p>
 * - {@code @SpringBootApplication}：包含自動設定、元件掃描、組態類別三大功能。<br>
 * - {@code @MapperScan}：告訴 MyBatis 哪個 package 下有 Mapper 介面，省去每支 Mapper 都要加 {@code @Mapper}。
 * </p>
 */
@SpringBootApplication
@MapperScan("com.example.worldapi.mapper")
public class WorldApiApplication {

    /**
     * 程式進入點：把控制權交給 Spring Boot 啟動容器。
     */
    public static void main(String[] args) {
        // 啟動 Spring 容器，會掃描 com.example.worldapi 底下所有 @Component / @Service / @RestController 等
        SpringApplication.run(WorldApiApplication.class, args);
    }
}
