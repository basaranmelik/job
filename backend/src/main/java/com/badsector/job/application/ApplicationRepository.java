package com.badsector.job.application;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface ApplicationRepository extends JpaRepository<Application, UUID> {

    List<Application> findByStudentId(UUID studentId);

    List<Application> findByJobListingId(UUID jobListingId);

    Optional<Application> findByStudentIdAndJobListingId(UUID studentId, UUID jobListingId);

    boolean existsByStudentIdAndJobListingId(UUID studentId, UUID jobListingId);
}
