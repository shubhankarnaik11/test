package com.codebaseqa.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import lombok.Data;

public class ApiDtos {

    // ── Ingestion ──────────────────────────────────────────────

    @Data
    public static class IngestRequest {
        @NotBlank(message = "Repository URL is required")
        @Pattern(
            regexp = "https://github\\.com/[\\w.-]+/[\\w.-]+",
            message = "Must be a valid GitHub URL (https://github.com/owner/repo)"
        )
        private String repoUrl;
    }

    @Data
    public static class IngestResponse {
        private Long repositoryId;
        private String repoUrl;
        private String status;
        private String message;

        public static IngestResponse of(Long id, String url, String status, String message) {
            IngestResponse r = new IngestResponse();
            r.repositoryId = id;
            r.repoUrl = url;
            r.status = status;
            r.message = message;
            return r;
        }
    }

    // ── Query ──────────────────────────────────────────────────

    @Data
    public static class QueryRequest {
        @NotNull(message = "Repository ID is required")
        private Long repositoryId;

        @NotBlank(message = "Question is required")
        private String question;
    }

    @Data
    public static class QueryResponse {
        private String answer;
        private String repoName;
        private int chunksUsed;

        public static QueryResponse of(String answer, String repoName, int chunksUsed) {
            QueryResponse r = new QueryResponse();
            r.answer = answer;
            r.repoName = repoName;
            r.chunksUsed = chunksUsed;
            return r;
        }
    }

    // ── Status ─────────────────────────────────────────────────

    @Data
    public static class StatusResponse {
        private Long id;
        private String repoUrl;
        private String repoName;
        private String status;
        private int totalChunks;
        private String errorMessage;
    }
}
