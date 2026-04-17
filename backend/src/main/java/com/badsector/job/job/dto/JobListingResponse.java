package com.badsector.job.job.dto;

import com.badsector.job.job.JobStatus;
import com.badsector.job.job.JobType;
import com.badsector.job.student.JobSkill;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Set;
import java.util.UUID;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class JobListingResponse {

    private UUID id;
    private String title;
    private String description;
    private JobType jobType;
    private JobStatus status;
    private String location;
    private BigDecimal hourlyRate;
    private BigDecimal dailyRate;
    private String workingHours;
    private LocalDate startDate;
    private LocalDate endDate;
    private LocalDate applicationDeadline;
    private Integer maxApplicants;
    private Integer minAge;
    private Integer maxAge;
    private Set<JobSkill> requiredSkills;
    private UUID companyId;
    private String companyName;
    private LocalDateTime createdAt;
}
