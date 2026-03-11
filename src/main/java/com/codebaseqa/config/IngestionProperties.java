package com.codebaseqa.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Configuration;

import java.util.List;

@Configuration
@ConfigurationProperties(prefix = "app.ingestion")
@Data
public class IngestionProperties {

    private String cloneBaseDir;
    private List<String> supportedExtensions;
    private long maxFileSizeKb;
    private int chunkSize;
    private int chunkOverlap;
}
