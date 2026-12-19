package com.adaptivecoach.api.repository;

import com.adaptivecoach.api.model.SolutionEntity;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface SolutionRepository extends JpaRepository<SolutionEntity, Long> {
    Optional<SolutionEntity> findByRepoSourceAndFilePath(String repoSource, String filePath);
    List<SolutionEntity> findAllByOrderByNextReviewAtAscIdAsc();
    List<SolutionEntity> findByNextReviewAtLessThanEqualOrderByMasteryScoreAscNextReviewAtAsc(Instant cutoff);
}
