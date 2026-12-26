package fr.suivicandidatures.application;

import java.time.LocalDate;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

/** Chaque requête filtre sur l'utilisateur : personne ne peut lire les candidatures d'un autre. */
public interface JobApplicationRepository extends JpaRepository<JobApplication, Long> {

    List<JobApplication> findByUserIdAndStatusInOrderByUpdatedAtDescIdDesc(Long userId,
            Collection<ApplicationStatus> statuses);

    Optional<JobApplication> findByIdAndUserId(Long id, Long userId);

    @Query("select a.status as status, count(a) as total from JobApplication a where a.userId = :userId group by a.status")
    List<StatusCount> countByStatus(Long userId);

    long countByUserIdAndStatusInAndFollowUpOnLessThanEqual(Long userId,
            Collection<ApplicationStatus> statuses, LocalDate date);

    List<JobApplication> findByUserIdAndStatusNotAndAppliedOnBetweenOrderByAppliedOnAscIdAsc(Long userId,
            ApplicationStatus excluded, LocalDate from, LocalDate to);

    interface StatusCount {
        ApplicationStatus getStatus();

        long getTotal();
    }
}
