package com.codebaseqa;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableAsync;

@SpringBootApplication
@EnableAsync // Ingestion runs async so API doesn't block
public class CodebaseQaAgentApplication {

    public static void main(String[] args) {
        SpringApplication.run(CodebaseQaAgentApplication.class, args);
    }
}
