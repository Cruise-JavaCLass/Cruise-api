package com.cruise.auth.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PassengerLoginRequest {

    @NotBlank(message = "Cabin number is required")
    private String cabinNumber;

    @NotBlank(message = "Verification info is required")
    private String verification;
}
