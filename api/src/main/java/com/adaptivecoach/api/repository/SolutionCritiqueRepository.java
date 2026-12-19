package com.adaptivecoach.api.repository;

import com.adaptivecoach.api.model.SolutionCritiqueEntity;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface SolutionCritiqueRepository extends JpaRepository<SolutionCritiqueEntity, Long> {
    Optional<SolutionCritiqueEntity> findBySolutionId(Long solutionId);
}
