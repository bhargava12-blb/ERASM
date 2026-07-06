package com.erasm;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.data.jpa.repository.config.EnableJpaAuditing;

/**
 * Entry point for the Enterprise Resource Allocation & Skill Management System (ERASM).
 *
 * This application allows IT service organizations to manage employees, their skills,
 * ongoing projects and the allocation of people to those projects through a controlled
 * approval workflow.
 */
@SpringBootApplication
@EnableJpaAuditing(auditorAwareRef = "auditorAwareImpl")
public class ErasmApplication {

    public static void main(String[] args) {
        SpringApplication.run(ErasmApplication.class, args);
    }

}
