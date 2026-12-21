package com.gengyibo;

import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@SpringBootApplication
@MapperScan("com.gengyibo.mapper")
public class AiAlertV1Application {

    public static void main(String[] args) {
        System.out.println("启动");
        SpringApplication.run(AiAlertV1Application.class, args);
    }

}
