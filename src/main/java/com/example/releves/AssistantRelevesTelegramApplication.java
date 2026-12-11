package com.example.releves;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;

@SpringBootApplication
@ConfigurationPropertiesScan
public class AssistantRelevesTelegramApplication {

    public static void main(String[] args) {
        SpringApplication.run(AssistantRelevesTelegramApplication.class, args);
    }

}
