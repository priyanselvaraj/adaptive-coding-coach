-- V1__init_coach_schema.sql
-- MySQL 8+ schema for Adaptive Coding Interview Coach

CREATE TABLE IF NOT EXISTS solutions (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    repo_source VARCHAR(255) NOT NULL,
    file_path VARCHAR(512) NOT NULL,
    problem_title VARCHAR(255) NOT NULL,
    language VARCHAR(32) NOT NULL DEFAULT 'Java',
    dsa_pattern VARCHAR(64) NOT NULL,
    difficulty VARCHAR(32) NOT NULL DEFAULT 'MEDIUM',
    source_code MEDIUMTEXT NOT NULL,
    mastery_score INT NOT NULL DEFAULT 50,
    ease_factor DECIMAL(4,2) NOT NULL DEFAULT 2.50,
    interval_days INT NOT NULL DEFAULT 1,
    repetitions INT NOT NULL DEFAULT 0,
    last_reviewed_at TIMESTAMP NULL,
    next_review_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    UNIQUE KEY uk_repo_file (repo_source, file_path),
    INDEX idx_solutions_pattern (dsa_pattern),
    INDEX idx_solutions_next_review (next_review_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS solution_critiques (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    solution_id BIGINT NOT NULL UNIQUE,
    model_name VARCHAR(120) NOT NULL,
    time_complexity VARCHAR(64) NOT NULL,
    space_complexity VARCHAR(64) NOT NULL,
    detected_pattern VARCHAR(64) NOT NULL,
    code_quality_score INT NOT NULL,
    edge_cases_json TEXT NOT NULL,
    improvement_notes TEXT NOT NULL,
    follow_up_problem VARCHAR(255) NOT NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_critiques_solution FOREIGN KEY (solution_id) REFERENCES solutions(id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS review_logs (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    solution_id BIGINT NOT NULL,
    rating ENUM('AGAIN', 'HARD', 'GOOD', 'EASY') NOT NULL,
    previous_interval_days INT NOT NULL,
    new_interval_days INT NOT NULL,
    reviewed_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_review_logs_solution FOREIGN KEY (solution_id) REFERENCES solutions(id) ON DELETE CASCADE,
    INDEX idx_review_logs_solution (solution_id, reviewed_at DESC)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
