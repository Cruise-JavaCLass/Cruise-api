package com.cruise.auth.service;

import com.cruise.auth.dto.VerifiedPassengerDto;

import java.util.Optional;

public interface PassengerVerificationClient {
    Optional<VerifiedPassengerDto> verify(String cabinNumber, String verification);
}
