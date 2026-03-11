package com.codebaseqa.controller;

import com.codebaseqa.dto.ApiDtos.*;
import com.codebaseqa.service.IngestionService;
import com.codebaseqa.service.QueryService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
public class CodebaseController {

    private final IngestionService ingestionService;
    private final QueryService queryService;

    /**
     * POST /api/repositories
     * Starts ingestion of a GitHub repository (async).
     *
     * Body: { "repoUrl": "https://github.com/owner/repo" }
     */
    @PostMapping("/repositories")
    public ResponseEntity<IngestResponse> ingestRepository(@Valid @RequestBody IngestRequest request) {
        IngestResponse response = ingestionService.startIngestion(request);
        return ResponseEntity.status(HttpStatus.ACCEPTED).body(response);
    }

    /**
     * GET /api/repositories/{id}/status
     * Polls ingestion status.
     */
    @GetMapping("/repositories/{id}/status")
    public ResponseEntity<StatusResponse> getStatus(@PathVariable Long id) {
        return ResponseEntity.ok(ingestionService.getStatus(id));
    }

    /**
     * POST /api/query
     * Ask a question about an ingested repository.
     *
     * Body: { "repositoryId": 1, "question": "Where is the payment logic?" }
     */
    @PostMapping("/query")
    public ResponseEntity<QueryResponse> query(@Valid @RequestBody QueryRequest request) {
        QueryResponse response = queryService.query(request.getRepositoryId(), request.getQuestion());
        return ResponseEntity.ok(response);
    }

}
