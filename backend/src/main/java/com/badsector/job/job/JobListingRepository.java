package com.badsector.job.job;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

import java.util.List;
import java.util.UUID;

public interface JobListingRepository extends JpaRepository<JobListing, UUID>,
        JpaSpecificationExecutor<JobListing> {

    Page<JobListing> findByCompanyId(UUID companyId, Pageable pageable);

    List<JobListing> findByStatus(JobStatus status);

    List<JobListing> findByStatusAndJobType(JobStatus status, JobType jobType);
}
