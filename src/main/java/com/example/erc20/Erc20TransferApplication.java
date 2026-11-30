package com.example.erc20;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;

@SpringBootApplication
@ConfigurationPropertiesScan
public class Erc20TransferApplication {
    public static void main(String[] args) {
        SpringApplication.run(Erc20TransferApplication.class, args);
    }
}
