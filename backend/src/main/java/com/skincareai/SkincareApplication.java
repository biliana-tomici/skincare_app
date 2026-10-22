package com.skincareai;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;

@SpringBootApplication
@ConfigurationPropertiesScan
public class SkincareApplication {

    public static void main(String[] args) {
        SpringApplication.run(SkincareApplication.class, args);
    }
}
