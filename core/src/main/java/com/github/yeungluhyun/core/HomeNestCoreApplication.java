package com.github.yeungluhyun.core;


import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Paths;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

import org.springframework.boot.persistence.autoconfigure.EntityScan;
import org.springframework.data.jpa.repository.config.EnableJpaRepositories;

@SpringBootApplication(scanBasePackages = "com.github.yeungluhyun")
@EnableJpaRepositories(basePackages = "com.github.yeungluhyun.service.repositry")
@EntityScan(basePackages = "com.github.yeungluhyun.service")
public class HomeNestCoreApplication {
    
    public static void main(String[] args) throws IOException
    {
        Files.createDirectories(Paths.get("data"));   // 先建目录
        SpringApplication.run(HomeNestCoreApplication.class, args);
    }
}
