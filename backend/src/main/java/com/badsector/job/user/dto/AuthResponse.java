package com.badsector.job.user.dto;

import com.badsector.job.user.Role;
import com.fasterxml.jackson.annotation.JsonIgnore;
import lombok.AllArgsConstructor;
import lombok.Data;

@Data
@AllArgsConstructor
public class AuthResponse {

    private String accessToken;
    @JsonIgnore
    private String refreshToken;
    private String email;
    private Role role;
}
