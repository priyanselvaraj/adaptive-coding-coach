package com.adaptivecoach.api.model;

import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(name = "review_logs")
public class ReviewLogEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "solution_id", nullable = false)
    private SolutionEntity solution;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 16)
    private ReviewRating rating;

    @Column(name = "previous_interval_days", nullable = false)
    private int previousIntervalDays;

    @Column(name = "new_interval_days", nullable = false)
    private int newIntervalDays;

    @Column(name = "reviewed_at", nullable = false, updatable = false)
    private Instant reviewedAt = Instant.now();

    public Long getId() { return id; }
    public SolutionEntity getSolution() { return solution; }
    public void setSolution(SolutionEntity solution) { this.solution = solution; }
    public ReviewRating getRating() { return rating; }
    public void setRating(ReviewRating rating) { this.rating = rating; }
    public int getPreviousIntervalDays() { return previousIntervalDays; }
    public void setPreviousIntervalDays(int previousIntervalDays) { this.previousIntervalDays = previousIntervalDays; }
    public int getNewIntervalDays() { return newIntervalDays; }
    public void setNewIntervalDays(int newIntervalDays) { this.newIntervalDays = newIntervalDays; }
}
