package com.iecms;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@EnableScheduling
public class IecmsApplication {
    public static void main(String[] args) {
        SpringApplication.run(IecmsApplication.class, args);
    }

}
