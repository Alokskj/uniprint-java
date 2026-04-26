package com.uniprint;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * Main Application class for UniPrint Backend
 * This is the entry point for the Spring Boot application
 */
@SpringBootApplication
public class UniPrintApplication {

    public static void main(String[] args) {
        SpringApplication.run(UniPrintApplication.class, args);
        System.out.println("Server is running at port " +
            System.getProperty("server.port", "5000"));
    }
}
