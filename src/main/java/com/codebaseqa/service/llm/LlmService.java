package com.codebaseqa.service.llm;

import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.document.Document;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.stream.Collectors;

@Slf4j
@Service
public class LlmService {

    private final ChatClient chatClient;

    private static final String SYSTEM_PROMPT = """
            You are an expert software engineer assistant that helps developers understand codebases.
            
            You will be given:
            1. A question about a codebase
            2. Relevant code snippets extracted from that codebase (with file paths)
            
            Instructions:
            - Answer the question based ONLY on the provided code snippets
            - Reference specific file paths when explaining code (e.g., "In UserService.java...")
            - If the answer cannot be determined from the snippets, say so clearly
            - Use technical language appropriate for an experienced backend developer
            - Be concise but complete
            """;

    // Build ChatClient once at startup, reuse for every request
    public LlmService(ChatClient.Builder chatClientBuilder) {
        this.chatClient = chatClientBuilder
                .defaultSystem(SYSTEM_PROMPT)
                .build();
    }

    /**
     * Sends the user question + retrieved context to the LLM and returns its answer.
     *
     * @param question       User's natural language question
     * @param contextChunks  Relevant code chunks from pgvector similarity search
     * @return LLM-generated answer
     */
    public String answer(String question, List<Document> contextChunks) {
        String context = buildContext(contextChunks);

        String userMessage = String.format("""
                Here are the relevant code snippets from the codebase:
                
                %s
                
                ---
                Question: %s
                """, context, question);

        log.debug("Calling LLM with {} context chunks", contextChunks.size());

        return chatClient
                .prompt()
                .user(userMessage)
                .call()
                .content();
    }

    private String buildContext(List<Document> chunks) {
        return chunks.stream()
                .map(doc -> String.format(
                        "### %s\n```\n%s\n```",
                        doc.getMetadata().getOrDefault("filePath", "unknown"),
                        doc.getText()
                ))
                .collect(Collectors.joining("\n\n"));
    }
}
