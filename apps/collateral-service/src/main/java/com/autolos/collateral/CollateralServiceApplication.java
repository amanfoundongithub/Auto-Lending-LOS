package com.autolos.collateral;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@SpringBootApplication(scanBasePackages = {"com.autolos.collateral", "com.autolos.logging"})
public class CollateralServiceApplication {
    public static void main(String[] args) {
        SpringApplication.run(CollateralServiceApplication.class, args);
    }
}