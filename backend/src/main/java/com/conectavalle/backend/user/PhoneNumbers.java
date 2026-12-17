package com.conectavalle.backend.user;

import com.conectavalle.backend.common.exception.RequestException;

import org.springframework.http.HttpStatus;

public final class PhoneNumbers {

    private PhoneNumbers() {
    }

    public static String normalize(String raw, String fieldLabel) {

        if (raw == null || raw.isBlank()) {
            return null;
        }

        String digits = raw.strip().replaceAll("[\\s()-]", "");

        if (digits.startsWith("+")) {
            digits = digits.substring(1);
        }

        if (digits.startsWith("57") && digits.length() == 12) {
            digits = digits.substring(2);
        }

        if (!digits.matches("3[0-9]{9}")) {
            throw new RequestException(
                    HttpStatus.BAD_REQUEST,
                    "El " + fieldLabel + " debe ser un celular colombiano de 10 dígitos.");
        }

        return digits;
    }
}
