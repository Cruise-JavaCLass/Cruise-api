package com.cruise.activity.dto;

import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class HealthDeclarationRequest {

    @NotNull(message = "Trạng thái hoàn thành khai báo y tế không được để trống")
    private Boolean healthDeclarationCompleted;

    private Boolean hasHealthSymptoms;
}
