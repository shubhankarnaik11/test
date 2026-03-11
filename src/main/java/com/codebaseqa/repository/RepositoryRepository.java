package com.codebaseqa.repository;


import com.codebaseqa.model.GithubRepository;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface RepositoryRepository extends JpaRepository<GithubRepository, Long> {

    Optional<GithubRepository> findByRepoUrl(String repoUrl);

    boolean existsByRepoUrl(String repoUrl);
}
