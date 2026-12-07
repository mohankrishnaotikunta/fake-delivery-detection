package com.delivery.verify;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;

@SpringBootApplication
@ConfigurationPropertiesScan
public class FakeDeliveryApplication {
    public static void main(String[] args) {
        SpringApplication.run(FakeDeliveryApplication.class, args);
    }
}
