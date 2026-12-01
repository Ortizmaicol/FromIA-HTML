package com.formai;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableAsync;

@SpringBootApplication
@EnableAsync
public class FormAiApplication {

    public static void main(String[] args) {
        SpringApplication.run(FormAiApplication.class, args);
    }
}
