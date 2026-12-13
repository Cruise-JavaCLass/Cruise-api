package com.cruise.activity.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PassengerVerifyRequest {

    @NotBlank(message = "Số phòng buồng không được để trống")
    private String cabinNumber;

    @NotBlank(message = "Thông tin xác thực không được để trống")
    private String verification;
}
