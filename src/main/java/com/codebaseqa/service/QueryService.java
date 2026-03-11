package com.codebaseqa.service;

import com.codebaseqa.dto.ApiDtos.QueryResponse;
import com.codebaseqa.exception.ResourceNotFoundException;
import com.codebaseqa.exception.RepositoryNotReadyException;
import com.codebaseqa.model.GithubRepository;
import com.codebaseqa.repository.RepositoryRepository;
import com.codebaseqa.service.llm.LlmService;
import com.codebaseqa.service.retrieval.RetrievalService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.document.Document;
import org.springframework.stereotype.Service;

import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class QueryService {

    private final RepositoryRepository repositoryRepository;
    private final RetrievalService retrievalService;
    private final LlmService llmService;

    /**
     * RAG pipeline: retrieve relevant chunks → send to LLM → return answer.
     */
    public QueryResponse query(Long repositoryId, String question) {
        log.info("Query received - repoId: {}, question: '{}'", repositoryId, question);
        long startTime = System.currentTimeMillis();

        GithubRepository repo = repositoryRepository.findById(repositoryId)
                .orElseThrow(() -> new ResourceNotFoundException("Repository not found: " + repositoryId));

        if (repo.getStatus() != GithubRepository.IngestionStatus.COMPLETED) {
            throw new RepositoryNotReadyException(
                    "Repository '" + repo.getRepoName() + "' is not ready. Status: " + repo.getStatus()
            );
        }

        // Retrieve relevant code chunks from pgvector
        List<Document> relevantChunks = retrievalService.findRelevantChunks(question, repo.getRepoName());
        log.debug("Retrieved {} chunks from pgvector for repo '{}'", relevantChunks.size(), repo.getRepoName());

        if (relevantChunks.isEmpty()) {
            log.warn("No relevant chunks found for question '{}' in repo '{}'", question, repo.getRepoName());
            return QueryResponse.of(
                    "I couldn't find relevant code in this repository to answer your question. Try rephrasing.",
                    repo.getRepoName(),
                    0
            );
        }

        // Send chunks + question to the LLM
        String answer = llmService.answer(question, relevantChunks);

        long elapsed = System.currentTimeMillis() - startTime;
        log.info("Query completed in {}ms - repo: '{}', chunks used: {}", elapsed, repo.getRepoName(), relevantChunks.size());

        return QueryResponse.of(answer, repo.getRepoName(), relevantChunks.size());
    }
}
