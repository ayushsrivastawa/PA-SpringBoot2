package com.pa.agent;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@SpringBootApplication
public class PersonalAssistantApplication {
    public static void main(String[] args) {
        SpringApplication.run(PersonalAssistantApplication.class, args);
        System.out.println("\n========================================");
        System.out.println("  Personal AI Assistant is running!");
        System.out.println("  Open: http://localhost:8080");
        System.out.println("========================================\n");
    }
}
