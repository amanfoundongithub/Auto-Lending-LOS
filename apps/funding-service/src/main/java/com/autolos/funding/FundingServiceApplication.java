package com.autolos.funding;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@SpringBootApplication(scanBasePackages = {"com.autolos.funding", "com.autolos.messaging", "com.autolos.logging"})
public class FundingServiceApplication {
    public static void main(String[] args) {
        SpringApplication.run(FundingServiceApplication.class, args);
    }
}