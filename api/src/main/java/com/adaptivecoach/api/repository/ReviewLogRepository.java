package com.adaptivecoach.api.repository;

import com.adaptivecoach.api.model.ReviewLogEntity;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ReviewLogRepository extends JpaRepository<ReviewLogEntity, Long> {}
