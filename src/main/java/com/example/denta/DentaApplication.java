package com.example.denta;

import java.time.Clock;
import java.time.ZoneId;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.Bean;

@SpringBootApplication
public class DentaApplication {
    public static void main(String[] args) {
        SpringApplication.run(DentaApplication.class, args);
    }

    @Bean
    Clock clinicClock() {
        return Clock.system(ZoneId.of("Asia/Bishkek"));
    }
}
