package com.badsector.job.job;

import com.badsector.job.common.exception.ForbiddenException;
import com.badsector.job.common.exception.ResourceNotFoundException;
import com.badsector.job.company.CompanyProfile;
import com.badsector.job.company.CompanyProfileRepository;
import com.badsector.job.job.dto.JobListingRequest;
import com.badsector.job.job.dto.JobListingResponse;
import com.badsector.job.student.JobSkill;
import com.badsector.job.user.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class JobListingService {

    private final JobListingRepository jobListingRepository;
    private final CompanyProfileRepository companyProfileRepository;
    private final UserRepository userRepository;

    public Page<JobListingResponse> getActiveListings(
            JobType type,
            String location,
            Set<JobSkill> skills,
            BigDecimal minHourlyRate,
            BigDecimal maxHourlyRate,
            BigDecimal minDailyRate,
            BigDecimal maxDailyRate,
            Pageable pageable) {

        Specification<JobListing> spec = JobListingSpec.isActive();
        if (type != null)                        spec = spec.and(JobListingSpec.hasType(type));
        if (location != null)                    spec = spec.and(JobListingSpec.locationContains(location));
        if (skills != null && !skills.isEmpty()) spec = spec.and(JobListingSpec.hasAnySkill(skills));
        if (minHourlyRate != null)               spec = spec.and(JobListingSpec.minHourlyRate(minHourlyRate));
        if (maxHourlyRate != null)               spec = spec.and(JobListingSpec.maxHourlyRate(maxHourlyRate));
        if (minDailyRate != null)                spec = spec.and(JobListingSpec.minDailyRate(minDailyRate));
        if (maxDailyRate != null)                spec = spec.and(JobListingSpec.maxDailyRate(maxDailyRate));

        return jobListingRepository.findAll(spec, pageable).map(this::toResponse);
    }

    @Cacheable(value = "listing", key = "#id")
    public JobListingResponse getListingById(UUID id) {
        return jobListingRepository.findById(id)
                .map(this::toResponse)
                .orElseThrow(() -> new ResourceNotFoundException("JobListing", id));
    }

    public Page<JobListingResponse> getMyListings(String email, Pageable pageable) {
        CompanyProfile company = getCompanyByEmail(email);
        return jobListingRepository.findByCompanyId(company.getId(), pageable)
                .map(this::toResponse);
    }

    @Transactional
    public JobListingResponse create(JobListingRequest request, String email) {
        CompanyProfile company = getCompanyByEmail(email);
        JobListing listing = new JobListing();
        applyRequest(listing, request);
        listing.setCompany(company);
        listing.setStatus(JobStatus.DRAFT);
        listing.setRequiredSkills(request.getRequiredSkills() != null
                ? request.getRequiredSkills()
                : EnumSet.noneOf(com.badsector.job.student.JobSkill.class));
        return toResponse(jobListingRepository.save(listing));
    }

    @Transactional
    @CacheEvict(value = "listing", key = "#id")
    public JobListingResponse update(UUID id, JobListingRequest request, String email) {
        JobListing listing = getOwnedListing(id, email);
        if (listing.getStatus() == JobStatus.EXPIRED || listing.getStatus() == JobStatus.CLOSED) {
            throw new ForbiddenException("Kapatılmış veya süresi dolmuş ilan düzenlenemez.");
        }
        applyRequest(listing, request);
        if (request.getRequiredSkills() != null) {
            listing.setRequiredSkills(request.getRequiredSkills());
        }
        return toResponse(jobListingRepository.save(listing));
    }

    @Transactional
    @CacheEvict(value = "listing", key = "#id")
    public void delete(UUID id, String email) {
        JobListing listing = getOwnedListing(id, email);
        if (listing.getStatus() != JobStatus.DRAFT) {
            throw new ForbiddenException("Sadece taslak ilanlar silinebilir.");
        }
        jobListingRepository.delete(listing);
    }

    @Transactional
    @CacheEvict(value = "listing", key = "#id")
    public JobListingResponse publish(UUID id, String email) {
        JobListing listing = getOwnedListing(id, email);
        if (listing.getStatus() != JobStatus.DRAFT) {
            throw new ForbiddenException("Sadece taslak ilanlar yayınlanabilir.");
        }
        listing.setStatus(JobStatus.ACTIVE);
        return toResponse(jobListingRepository.save(listing));
    }

    @Transactional
    @CacheEvict(value = "listing", key = "#id")
    public JobListingResponse close(UUID id, String email) {
        JobListing listing = getOwnedListing(id, email);
        if (listing.getStatus() != JobStatus.ACTIVE) {
            throw new ForbiddenException("Sadece aktif ilanlar kapatılabilir.");
        }
        listing.setStatus(JobStatus.CLOSED);
        return toResponse(jobListingRepository.save(listing));
    }

    @CacheEvict(value = "listing", key = "#id")
    public void evictListingCache(UUID id) {}

    private CompanyProfile getCompanyByEmail(String email) {
        UUID userId = userRepository.findByEmail(email)
                .orElseThrow(() -> new ResourceNotFoundException("Kullanıcı bulunamadı."))
                .getId();
        return companyProfileRepository.findByUserId(userId)
                .orElseThrow(() -> new ResourceNotFoundException("Şirket profili bulunamadı."));
    }

    private JobListing getOwnedListing(UUID id, String email) {
        CompanyProfile company = getCompanyByEmail(email);
        JobListing listing = jobListingRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("JobListing", id));
        if (!listing.getCompany().getId().equals(company.getId())) {
            throw new ForbiddenException("Bu ilana erişim yetkiniz yok.");
        }
        return listing;
    }

    private void applyRequest(JobListing listing, JobListingRequest request) {
        listing.setTitle(request.getTitle());
        listing.setDescription(request.getDescription());
        listing.setJobType(request.getJobType());
        listing.setLocation(request.getLocation());
        listing.setHourlyRate(request.getHourlyRate());
        listing.setDailyRate(request.getDailyRate());
        listing.setWorkingHours(request.getWorkingHours());
        listing.setStartDate(request.getStartDate());
        listing.setEndDate(request.getEndDate());
        listing.setApplicationDeadline(request.getApplicationDeadline());
        listing.setMaxApplicants(request.getMaxApplicants());
        listing.setMinAge(request.getMinAge());
        listing.setMaxAge(request.getMaxAge());
    }

    private JobListingResponse toResponse(JobListing listing) {
        return new JobListingResponse(
                listing.getId(),
                listing.getTitle(),
                listing.getDescription(),
                listing.getJobType(),
                listing.getStatus(),
                listing.getLocation(),
                listing.getHourlyRate(),
                listing.getDailyRate(),
                listing.getWorkingHours(),
                listing.getStartDate(),
                listing.getEndDate(),
                listing.getApplicationDeadline(),
                listing.getMaxApplicants(),
                listing.getMinAge(),
                listing.getMaxAge(),
                listing.getRequiredSkills(),
                listing.getCompany().getId(),
                listing.getCompany().getCompanyName(),
                listing.getCreatedAt()
        );
    }
}
