package com.badsector.job.user.dto;

import com.badsector.job.user.Role;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import lombok.Data;

@Data
public class RegisterRequest {

    @Email
    @NotBlank
    private String email;

    @NotBlank
    @Pattern(
        regexp = "^(?=.*[a-z])(?=.*[A-Z])(?=.*\\d).{8,}$",
        message = "Şifre en az 8 karakter, bir büyük harf, bir küçük harf ve bir rakam içermelidir."
    )
    private String password;

    @NotBlank
    @Pattern(
        regexp = "^\\+90[0-9]{10}$",
        message = "Telefon numarası +90XXXXXXXXXX formatında olmalıdır."
    )
    private String phoneNumber;

    @NotNull
    private Role role;
}
