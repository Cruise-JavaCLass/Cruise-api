package com.cruise.auth.dto;

public record VerifiedPassengerDto(
        Long id,
        Long tourId,
        String fullName,
        String email,
        String phoneNumber,
        String cabinNumber,
        String rfidTag,
        String qrCode,
        String tourPackage,
        String bleZone,
        String checkInStatus
) {
}
