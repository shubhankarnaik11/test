package com.codebaseqa.service.ingestion;

import com.codebaseqa.config.IngestionProperties;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.eclipse.jgit.api.Git;
import org.eclipse.jgit.api.errors.GitAPIException;
import org.springframework.stereotype.Service;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Comparator;

@Slf4j
@Service
@RequiredArgsConstructor
public class GitCloneService {

    private final IngestionProperties props;

    /**
     * Clones a GitHub repository to a local temp directory.
     *
     * @param repoUrl  e.g. https://github.com/spring-projects/spring-petclinic
     * @param repoName e.g. spring-petclinic
     * @return Path to the cloned repo root
     */
    public Path cloneRepository(String repoUrl, String repoName) throws GitAPIException, IOException {
        Path targetDir = Path.of(props.getCloneBaseDir(), repoName);

        // Clean up if a previous clone exists (re-ingest scenario)
        if (Files.exists(targetDir)) {
            log.info("Cleaning up existing clone at {}", targetDir);
            deleteDirectory(targetDir);
        }

        Files.createDirectories(targetDir);

        log.info("Cloning {} into {}", repoUrl, targetDir);

        Git.cloneRepository()
                .setURI(repoUrl)
                .setDirectory(targetDir.toFile())
                .setDepth(1)          // Shallow clone — we only need latest code, not history
                .setCloneAllBranches(false)
                .call()
                .close();

        log.info("Clone completed for {}", repoName);
        return targetDir;
    }

    /**
     * Deletes the cloned repo directory after ingestion is done.
     */
    public void cleanup(String repoName) throws IOException {
        Path targetDir = Path.of(props.getCloneBaseDir(), repoName);
        if (Files.exists(targetDir)) {
            deleteDirectory(targetDir);
            log.info("Cleaned up clone directory for {}", repoName);
        }
    }

    private void deleteDirectory(Path path) throws IOException {
        Files.walk(path)
                .sorted(Comparator.reverseOrder())
                .map(Path::toFile)
                .forEach(File::delete);
    }
}
