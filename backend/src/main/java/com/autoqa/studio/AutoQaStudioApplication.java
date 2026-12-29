package com.autoqa.studio;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@EnableScheduling
public class AutoQaStudioApplication {

    public static void main(String[] args) {
        SpringApplication.run(AutoQaStudioApplication.class, args);
    }
}
