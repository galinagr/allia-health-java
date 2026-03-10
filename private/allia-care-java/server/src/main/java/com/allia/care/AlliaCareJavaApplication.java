package com.allia.care;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@SpringBootApplication(scanBasePackages = "com.allia.care")
public class AlliaCareJavaApplication {

    public static void main(String[] args) {
        SpringApplication.run(AlliaCareJavaApplication.class, args);
    }
}
