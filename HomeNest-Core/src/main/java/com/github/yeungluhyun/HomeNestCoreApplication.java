package com.github.yeungluhyun;


import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Paths;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.data.jpa.repository.config.EnableJpaRepositories;

@SpringBootApplication
@EnableJpaRepositories(basePackages = "com.github.yeungluhyun.repositry")
public class HomeNestCoreApplication {
    
    public static void main(String[] args) throws IOException
    {
        Files.createDirectories(Paths.get("data"));   // 先建目录
        SpringApplication.run(HomeNestCoreApplication.class, args);
    }
}
