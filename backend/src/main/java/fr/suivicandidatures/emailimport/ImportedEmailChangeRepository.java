package fr.suivicandidatures.emailimport;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

public interface ImportedEmailChangeRepository extends JpaRepository<ImportedEmailChange, Long> {

    List<ImportedEmailChange> findByUserId(Long userId);
}
