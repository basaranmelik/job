package com.badsector.job.job.dto;

import com.badsector.job.job.JobType;
import com.badsector.job.student.JobSkill;
import jakarta.validation.constraints.*;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Set;

@Data
public class JobListingRequest {

    @NotBlank
    private String title;

    @NotBlank
    private String description;

    @NotNull
    private JobType jobType;

    @NotBlank
    private String location;

    @DecimalMin(value = "0.0", inclusive = false)
    private BigDecimal hourlyRate;

    @DecimalMin(value = "0.0", inclusive = false)
    private BigDecimal dailyRate;

    private String workingHours;

    private LocalDate startDate;

    private LocalDate endDate;

    @Future
    private LocalDate applicationDeadline;

    @Min(1)
    private Integer maxApplicants;

    @Min(18)
    @Max(65)
    private Integer minAge;

    @Min(18)
    @Max(65)
    private Integer maxAge;

    private Set<JobSkill> requiredSkills;
}
