package com.badsector.job.job;

import com.badsector.job.common.ApiResponse;
import com.badsector.job.common.PageResponse;
import com.badsector.job.job.dto.JobListingRequest;
import com.badsector.job.job.dto.JobListingResponse;
import com.badsector.job.student.JobSkill;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.util.Set;
import java.util.UUID;

@RestController
@RequestMapping("/api/jobs")
@RequiredArgsConstructor
public class JobListingController {

    private final JobListingService jobListingService;

    @GetMapping
    public ResponseEntity<ApiResponse<PageResponse<JobListingResponse>>> getListings(
            @RequestParam(required = false) JobType type,
            @RequestParam(required = false) String location,
            @RequestParam(required = false) Set<JobSkill> skills,
            @RequestParam(required = false) BigDecimal minHourlyRate,
            @RequestParam(required = false) BigDecimal maxHourlyRate,
            @RequestParam(required = false) BigDecimal minDailyRate,
            @RequestParam(required = false) BigDecimal maxDailyRate,
            @PageableDefault(size = 20, sort = "createdAt", direction = Sort.Direction.DESC) Pageable pageable) {
        return ResponseEntity.ok(ApiResponse.ok(PageResponse.of(
                jobListingService.getActiveListings(type, location, skills, minHourlyRate, maxHourlyRate, minDailyRate, maxDailyRate, pageable))));
    }

    @GetMapping("/{id}")
    public ResponseEntity<ApiResponse<JobListingResponse>> getListing(@PathVariable UUID id) {
        return ResponseEntity.ok(ApiResponse.ok(jobListingService.getListingById(id)));
    }

    @GetMapping("/my")
    @PreAuthorize("hasRole('COMPANY')")
    public ResponseEntity<ApiResponse<PageResponse<JobListingResponse>>> getMyListings(
            @AuthenticationPrincipal UserDetails userDetails,
            @PageableDefault(size = 20, sort = "createdAt", direction = Sort.Direction.DESC) Pageable pageable) {
        return ResponseEntity.ok(ApiResponse.ok(PageResponse.of(
                jobListingService.getMyListings(userDetails.getUsername(), pageable))));
    }

    @PostMapping
    @PreAuthorize("hasRole('COMPANY')")
    public ResponseEntity<ApiResponse<JobListingResponse>> create(
            @Valid @RequestBody JobListingRequest request,
            @AuthenticationPrincipal UserDetails userDetails) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok("İlan oluşturuldu.", jobListingService.create(request, userDetails.getUsername())));
    }

    @PatchMapping("/{id}")
    @PreAuthorize("hasRole('COMPANY')")
    public ResponseEntity<ApiResponse<JobListingResponse>> update(
            @PathVariable UUID id,
            @Valid @RequestBody JobListingRequest request,
            @AuthenticationPrincipal UserDetails userDetails) {
        return ResponseEntity.ok(ApiResponse.ok("İlan güncellendi.", jobListingService.update(id, request, userDetails.getUsername())));
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('COMPANY')")
    public ResponseEntity<ApiResponse<Void>> delete(
            @PathVariable UUID id,
            @AuthenticationPrincipal UserDetails userDetails) {
        jobListingService.delete(id, userDetails.getUsername());
        return ResponseEntity.ok(ApiResponse.ok("İlan silindi."));
    }

    @PostMapping("/{id}/publish")
    @PreAuthorize("hasRole('COMPANY')")
    public ResponseEntity<ApiResponse<JobListingResponse>> publish(
            @PathVariable UUID id,
            @AuthenticationPrincipal UserDetails userDetails) {
        return ResponseEntity.ok(ApiResponse.ok("İlan yayınlandı.", jobListingService.publish(id, userDetails.getUsername())));
    }

    @PostMapping("/{id}/close")
    @PreAuthorize("hasRole('COMPANY')")
    public ResponseEntity<ApiResponse<JobListingResponse>> close(
            @PathVariable UUID id,
            @AuthenticationPrincipal UserDetails userDetails) {
        return ResponseEntity.ok(ApiResponse.ok("İlan kapatıldı.", jobListingService.close(id, userDetails.getUsername())));
    }
}
