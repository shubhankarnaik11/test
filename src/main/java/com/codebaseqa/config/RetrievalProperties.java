package com.codebaseqa.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Configuration;

@Configuration
@ConfigurationProperties(prefix = "app.retrieval")
@Data
public class RetrievalProperties {

    private int topK;
    private double similarityThreshold;
}
