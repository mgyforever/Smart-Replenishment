package com.canting;

import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@SpringBootApplication
@MapperScan("com.canting.module.**.mapper")
public class CantingApplication {

    public static void main(String[] args) {
        SpringApplication.run(CantingApplication.class, args);
    }
}
