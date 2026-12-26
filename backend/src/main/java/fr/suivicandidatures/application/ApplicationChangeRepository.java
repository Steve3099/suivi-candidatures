package fr.suivicandidatures.application;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

public interface ApplicationChangeRepository extends JpaRepository<ApplicationChange, Long> {

    List<ApplicationChange> findByApplicationIdOrderByChangedAtDescIdAsc(Long applicationId);
}
