package com.github.smartnose.jsonstreamfaker;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.EnableConfigurationProperties;

@SpringBootApplication
@EnableConfigurationProperties
public class JsonStreamFakerApplication {
    public static void main(String[] args) {
        SpringApplication.run(JsonStreamFakerApplication.class, args);
    }
}