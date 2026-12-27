package com.deskmate;

import com.deskmate.config.JwtProperties;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.EnableConfigurationProperties;

@SpringBootApplication
@EnableConfigurationProperties(JwtProperties.class)
public class DeskMateApplication {

    public static void main(String[] args) {
        SpringApplication.run(DeskMateApplication.class, args);
    }
}
