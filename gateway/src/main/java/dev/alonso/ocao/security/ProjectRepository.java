package dev.alonso.ocao.security;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface ProjectRepository extends JpaRepository<Project, UUID> {

    Optional<Project> findByApiKeyHash(String hash);

    boolean existsByApiKeyHash(String hash);

    <S extends Project> S save(S project);
}
