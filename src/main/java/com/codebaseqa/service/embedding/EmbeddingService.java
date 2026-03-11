package com.codebaseqa.service.embedding;

import com.codebaseqa.service.ingestion.FileParserService.CodeChunk;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.document.Document;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.ai.vectorstore.filter.Filter;
import org.springframework.ai.vectorstore.filter.FilterExpressionBuilder;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Map;

@Slf4j
@Service
@RequiredArgsConstructor
public class EmbeddingService {

    private final VectorStore vectorStore;  // Spring AI auto-configures pgvector

    private static final int BATCH_SIZE = 3; // Send 5 chunks at a time to Ollama

    /**
     * Converts code chunks to Documents and stores them in pgvector in batches.
     * Batching prevents Ollama from getting overwhelmed on large repos.
     */
    public void embedAndStore(List<CodeChunk> chunks, String repoName) {
        List<Document> documents = chunks.stream()
                .map(chunk -> new Document(
                        chunk.content(),
                        Map.of(
                                "repoName",   repoName,
                                "filePath",   chunk.filePath(),
                                "chunkIndex", String.valueOf(chunk.chunkIndex())
                        )
                ))
                .toList();

        // Split into batches and send each batch to Ollama separately
        int total = documents.size();
        for (int i = 0; i < total; i += BATCH_SIZE) {
            int end = Math.min(i + BATCH_SIZE, total);
            List<Document> batch = documents.subList(i, end);
            vectorStore.add(batch);
            log.info("Embedded batch {}/{} for repo: {}", end, total, repoName);
        }

        log.info("Embedding complete for repo: {} ({} chunks)", repoName, total);
    }

    /**
     * Removes all vectors for a given repo (useful for re-ingestion).
     */
    public void deleteByRepo(String repoName) {
        Filter.Expression filter = new FilterExpressionBuilder()
                .eq("repoName", repoName)
                .build();
        vectorStore.delete(filter);  // pass the Filter.Expression object, not a String
        log.info("Deleted all vectors for repo: {}", repoName);
    }
}
