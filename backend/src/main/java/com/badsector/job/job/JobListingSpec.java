package com.badsector.job.job;

import com.badsector.job.student.JobSkill;
import jakarta.persistence.criteria.JoinType;
import org.springframework.data.jpa.domain.Specification;

import java.math.BigDecimal;
import java.util.Set;

public class JobListingSpec {

    private JobListingSpec() {}

    public static Specification<JobListing> isActive() {
        return (root, query, cb) -> cb.equal(root.get("status"), JobStatus.ACTIVE);
    }

    public static Specification<JobListing> hasType(JobType type) {
        return (root, query, cb) -> cb.equal(root.get("jobType"), type);
    }

    public static Specification<JobListing> locationContains(String location) {
        return (root, query, cb) ->
                cb.like(cb.lower(root.get("location")), "%" + location.toLowerCase() + "%");
    }

    public static Specification<JobListing> hasAnySkill(Set<JobSkill> skills) {
        return (root, query, cb) -> {
            query.distinct(true);
            return root.join("requiredSkills", JoinType.INNER).in(skills);
        };
    }

    public static Specification<JobListing> minHourlyRate(BigDecimal min) {
        return (root, query, cb) ->
                cb.greaterThanOrEqualTo(root.get("hourlyRate"), min);
    }

    public static Specification<JobListing> maxHourlyRate(BigDecimal max) {
        return (root, query, cb) ->
                cb.lessThanOrEqualTo(root.get("hourlyRate"), max);
    }

    public static Specification<JobListing> minDailyRate(BigDecimal min) {
        return (root, query, cb) ->
                cb.greaterThanOrEqualTo(root.get("dailyRate"), min);
    }

    public static Specification<JobListing> maxDailyRate(BigDecimal max) {
        return (root, query, cb) ->
                cb.lessThanOrEqualTo(root.get("dailyRate"), max);
    }
}
