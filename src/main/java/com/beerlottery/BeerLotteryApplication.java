package com.beerlottery;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.flyway.autoconfigure.FlywayAutoConfiguration;

@SpringBootApplication(exclude = FlywayAutoConfiguration.class)
public class BeerLotteryApplication {
    public static void main(String[] args) {
        SpringApplication.run(BeerLotteryApplication.class, args);
    }
}