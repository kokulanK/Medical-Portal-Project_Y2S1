package com.hospital.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import lombok.Getter;
import lombok.Setter;

@Getter @Setter
public class LabTechnicianRegistrationDto {
    @NotBlank
    private String fullName;

    @NotBlank @Email
    private String email;

    private String phone;

    @NotBlank
    private String password;

    @NotBlank
    private String confirmPassword;
}
