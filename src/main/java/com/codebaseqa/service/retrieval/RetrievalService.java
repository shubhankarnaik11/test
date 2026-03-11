package com.codebaseqa.service.retrieval;

import com.codebaseqa.config.RetrievalProperties;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.document.Document;
import org.springframework.ai.vectorstore.SearchRequest;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.ai.vectorstore.filter.FilterExpressionBuilder;
import org.springframework.stereotype.Service;

import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class RetrievalService {

    private final VectorStore vectorStore;
    private final RetrievalProperties props;

    /**
     * Searches for the most relevant code chunks for a given question,
     * filtered to a specific repository.
     *
     * @param question Natural language question from the user
     * @param repoName Filter results to this repo only
     * @return Top K most relevant Documents
     */
    public List<Document> findRelevantChunks(String question, String repoName) {
        log.debug("Searching for chunks - question: '{}', repo: '{}'", question, repoName);

        var filter = new FilterExpressionBuilder()
                .eq("repoName", repoName)
                .build();

        SearchRequest request = SearchRequest.builder()
                .query(question)
                .topK(props.getTopK())
                .similarityThreshold(props.getSimilarityThreshold())
                .filterExpression(filter)
                .build();

        List<Document> results = vectorStore.similaritySearch(request);

        log.debug("Found {} relevant chunks for question in repo '{}'", results.size(), repoName);
        return results;
    }
}
