package com.codebaseqa.service;

import com.codebaseqa.dto.ApiDtos.IngestRequest;
import com.codebaseqa.dto.ApiDtos.IngestResponse;
import com.codebaseqa.dto.ApiDtos.StatusResponse;
import com.codebaseqa.exception.ResourceNotFoundException;
import com.codebaseqa.model.GithubRepository;
import com.codebaseqa.repository.RepositoryRepository;
import com.codebaseqa.service.ingestion.IngestionOrchestrator;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class IngestionService {

    private final RepositoryRepository repositoryRepository;
    private final IngestionOrchestrator ingestionOrchestrator;

    public IngestResponse startIngestion(IngestRequest request) {
        String repoUrl  = request.getRepoUrl();
        String repoName = extractRepoName(repoUrl);

        if (repositoryRepository.existsByRepoUrl(repoUrl)) {
            GithubRepository existing = repositoryRepository.findByRepoUrl(repoUrl).get();

            // Allow retry if previous ingestion failed
            if (existing.getStatus() == GithubRepository.IngestionStatus.FAILED) {
                log.info("Re-ingesting failed repo: {} (id={})", repoName, existing.getId());
                existing.setStatus(GithubRepository.IngestionStatus.PENDING);
                existing.setErrorMessage(null);
                existing.setTotalChunks(0);
                repositoryRepository.save(existing);
                ingestionOrchestrator.ingest(existing.getId());
                return IngestResponse.of(
                        existing.getId(), repoUrl, "PENDING",
                        "Re-ingestion started. Poll /api/repositories/" + existing.getId() + "/status to track progress."
                );
            }

            // For all other statuses (PENDING, CLONING, PROCESSING, COMPLETED) block re-ingestion
            log.info("Repo already exists with status: {} (id={})", existing.getStatus(), existing.getId());
            return IngestResponse.of(
                    existing.getId(), repoUrl,
                    existing.getStatus().name(),
                    "Repository already exists with status: " + existing.getStatus()
            );
        }

        GithubRepository repo = GithubRepository.builder()
                .repoUrl(repoUrl)
                .repoName(repoName)
                .status(GithubRepository.IngestionStatus.PENDING)
                .build();

        repo = repositoryRepository.save(repo);
        log.info("Starting ingestion for repo: {} (id={})", repoName, repo.getId());

        // Pass only the ID across the thread boundary
        ingestionOrchestrator.ingest(repo.getId());

        return IngestResponse.of(
                repo.getId(), repoUrl, "PENDING",
                "Ingestion started. Poll /api/repositories/" + repo.getId() + "/status to track progress."
        );
    }

    public StatusResponse getStatus(Long repositoryId) {
        GithubRepository repo = repositoryRepository.findById(repositoryId)
                .orElseThrow(() -> new ResourceNotFoundException("Repository not found: " + repositoryId));

        return toStatusResponse(repo);
    }

    public List<StatusResponse> listAll() {
        return repositoryRepository.findAll().stream()
                .map(this::toStatusResponse)
                .toList();
    }

    private StatusResponse toStatusResponse(GithubRepository repo) {
        StatusResponse response = new StatusResponse();
        response.setId(repo.getId());
        response.setRepoUrl(repo.getRepoUrl());
        response.setRepoName(repo.getRepoName());
        response.setStatus(repo.getStatus().name());
        response.setTotalChunks(repo.getTotalChunks());
        response.setErrorMessage(repo.getErrorMessage());
        return response;
    }

    private String extractRepoName(String repoUrl) {
        // https://github.com/facebook/react -> "facebook-react"
        String[] parts = repoUrl.split("/");
        String owner = parts[parts.length - 2];
        String repo  = parts[parts.length - 1];
        return owner + "-" + repo;
    }
}
