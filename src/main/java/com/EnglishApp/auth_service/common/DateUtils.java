package com.EnglishApp.auth_service.common;

import java.time.Instant;
import java.time.LocalDateTime;

public final class DateUtils {
    private DateUtils() {
    }

    public static LocalDateTime now() {
        return LocalDateTime.now();
    }

    public static Instant instantNow() {
        return Instant.now();
    }
}
