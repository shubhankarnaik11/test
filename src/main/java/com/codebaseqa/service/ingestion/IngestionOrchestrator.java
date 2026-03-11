package com.codebaseqa.service.ingestion;

import com.codebaseqa.model.GithubRepository;
import com.codebaseqa.repository.RepositoryRepository;
import com.codebaseqa.service.embedding.EmbeddingService;
import com.codebaseqa.exception.ResourceNotFoundException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

import java.nio.file.Path;
import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class IngestionOrchestrator {

    private final GitCloneService gitCloneService;
    private final FileParserService fileParserService;
    private final EmbeddingService embeddingService;
    private final RepositoryRepository repositoryRepository;

    /**
     * Full pipeline: clone → parse → embed → store.
     * Accepts only the ID so we reload the entity fresh inside this thread,
     * avoiding JPA session issues across thread boundaries.
     */
    @Async
    public void ingest(Long repoId) {
        // Reload entity fresh in this thread's own JPA session
        GithubRepository repo = repositoryRepository.findById(repoId)
                .orElseThrow(() -> new ResourceNotFoundException("Repository not found: " + repoId));

        String repoUrl  = repo.getRepoUrl();
        String repoName = repo.getRepoName();

        try {
            // Step 1 — Clone
            updateStatus(repo, GithubRepository.IngestionStatus.CLONING);
            Path repoRoot = gitCloneService.cloneRepository(repoUrl, repoName);

            // Step 2 — Parse files into chunks
            updateStatus(repo, GithubRepository.IngestionStatus.PROCESSING);
            List<FileParserService.CodeChunk> chunks = fileParserService.parseRepository(repoRoot, repoName);

            // Step 3 — Embed chunks and store in pgvector
            embeddingService.embedAndStore(chunks, repoName);

            // Step 4 — Cleanup cloned files (no longer needed)
            gitCloneService.cleanup(repoName);

            // Step 5 — Mark complete
            repo.setTotalChunks(chunks.size());
            updateStatus(repo, GithubRepository.IngestionStatus.COMPLETED);
            log.info("Ingestion completed for {} ({} chunks)", repoName, chunks.size());

        } catch (Exception e) {
            log.error("Ingestion failed for {}: {}", repoName, e.getMessage(), e);
            repo.setErrorMessage(e.getMessage());
            updateStatus(repo, GithubRepository.IngestionStatus.FAILED);
        }
    }

    private void updateStatus(GithubRepository repo, GithubRepository.IngestionStatus status) {
        repo.setStatus(status);
        repositoryRepository.save(repo);
    }
}
