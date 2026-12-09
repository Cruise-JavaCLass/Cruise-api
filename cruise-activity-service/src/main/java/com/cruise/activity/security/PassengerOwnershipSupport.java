package com.cruise.activity.security;

import com.cruise.activity.exception.AccessDeniedException;
import com.cruise.common.enums.Role;
import com.cruise.common.security.VerifiedCaller;
import jakarta.servlet.http.HttpServletRequest;

import java.security.Principal;

/**
 * Enforces horizontal ownership for authenticated PASSENGER callers on guest self-service endpoints.
 */
public final class PassengerOwnershipSupport {

    private PassengerOwnershipSupport() {
    }

    public static void verifyPassengerAccess(HttpServletRequest request, Long targetPassengerId) {
        if (request == null) {
            return;
        }
        VerifiedCaller caller = extractVerifiedCaller(request);
        if (caller == null || caller.role() != Role.PASSENGER) {
            return;
        }
        if (targetPassengerId == null || !String.valueOf(targetPassengerId).equals(caller.username())) {
            throw new AccessDeniedException("Hành khách không có quyền truy cập dữ liệu của hành khách khác");
        }
    }

    public static Long resolveEffectivePassengerId(HttpServletRequest request, Long requestedPassengerId) {
        VerifiedCaller caller = request == null ? null : extractVerifiedCaller(request);
        if (caller != null && caller.role() == Role.PASSENGER) {
            if (requestedPassengerId != null && !String.valueOf(requestedPassengerId).equals(caller.username())) {
                throw new AccessDeniedException("Hành khách không có quyền truy cập dữ liệu của hành khách khác");
            }
            try {
                return Long.parseLong(caller.username());
            } catch (NumberFormatException ex) {
                throw new AccessDeniedException("Định danh hành khách không hợp lệ");
            }
        }
        return requestedPassengerId;
    }

    private static VerifiedCaller extractVerifiedCaller(HttpServletRequest request) {
        Object attr = request.getAttribute(VerifiedCaller.ATTRIBUTE);
        if (attr instanceof VerifiedCaller caller) {
            return caller;
        }
        Principal principal = request.getUserPrincipal();
        if (principal instanceof VerifiedCaller caller) {
            return caller;
        }
        return null;
    }
}
