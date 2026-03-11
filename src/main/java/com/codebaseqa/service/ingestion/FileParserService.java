package com.codebaseqa.service.ingestion;

import com.codebaseqa.config.IngestionProperties;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;

@Slf4j
@Service
@RequiredArgsConstructor
public class FileParserService {

    private final IngestionProperties props;

    /**
     * Represents a single chunk of code with its source metadata.
     */
    public record CodeChunk(
        String content,
        String filePath,    // Relative path within the repo (e.g. src/main/java/com/example/Foo.java)
        String repoName,
        int chunkIndex
    ) {}

    /**
     * Walks all files in a cloned repo, reads supported ones, and splits into chunks.
     *
     * @param repoRoot  Root directory of cloned repo
     * @param repoName  Repo name used as metadata
     * @return List of code chunks ready for embedding
     */
    public List<CodeChunk> parseRepository(Path repoRoot, String repoName) throws IOException {
        List<CodeChunk> chunks = new ArrayList<>();

        try (Stream<Path> paths = Files.walk(repoRoot)) {
            paths.filter(Files::isRegularFile)
                 .filter(this::isSupportedFile)
                 .filter(this::isWithinSizeLimit)
                 .forEach(file -> {
                     try {
                         String relativePath = repoRoot.relativize(file).toString();
                         String content = Files.readString(file);
                         List<CodeChunk> fileChunks = splitIntoChunks(content, relativePath, repoName);
                         chunks.addAll(fileChunks);
                         log.debug("Parsed {} -> {} chunks", relativePath, fileChunks.size());
                     } catch (IOException e) {
                         log.warn("Could not read file {}: {}", file, e.getMessage());
                     }
                 });
        }

        log.info("Total chunks extracted from {}: {}", repoName, chunks.size());
        return chunks;
    }

    /**
     * Splits file content into overlapping chunks.
     * Overlap preserves context across chunk boundaries (important for code).
     */
    private List<CodeChunk> splitIntoChunks(String content, String filePath, String repoName) {
        List<CodeChunk> chunks = new ArrayList<>();
        int size    = props.getChunkSize();
        int overlap = props.getChunkOverlap();
        int start   = 0;
        int index   = 0;

        while (start < content.length()) {
            int end = Math.min(start + size, content.length());

            // Snap to nearest newline so we never cut mid-line
            if (end < content.length()) {
                int newline = content.lastIndexOf('\n', end);
                if (newline > start) {
                    end = newline + 1; // include the newline character
                }
            }

            String chunk = content.substring(start, end);
            String enrichedChunk = String.format("// File: %s\n\n%s", filePath, chunk);
            chunks.add(new CodeChunk(enrichedChunk, filePath, repoName, index++));

            if (end == content.length()) break;

            // For overlap, snap back to nearest newline too
            int overlapStart = Math.max(start, end - overlap);
            int newlineOverlap = content.lastIndexOf('\n', overlapStart);
            start = (newlineOverlap > start) ? newlineOverlap + 1 : overlapStart;
        }

        return chunks;
    }
    private boolean isSupportedFile(Path path) {
        String fileName = path.getFileName().toString();
        // Skip hidden dirs (.git, .github, etc.)
        for (Path part : path) {
            if (part.toString().startsWith(".")) return false;
        }
        return props.getSupportedExtensions().stream()
                .anyMatch(ext -> fileName.endsWith(ext));
    }

    private boolean isWithinSizeLimit(Path path) {
        try {
            long sizeKb = Files.size(path) / 1024;
            return sizeKb <= props.getMaxFileSizeKb();
        } catch (IOException e) {
            return false;
        }
    }
}
