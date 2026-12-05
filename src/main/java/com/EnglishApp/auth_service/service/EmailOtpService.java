package com.EnglishApp.auth_service.service;

import com.EnglishApp.auth_service.domain.model.EmailVerificationOtp;
import com.EnglishApp.auth_service.domain.model.User;

public interface EmailOtpService {
    EmailVerificationOtp createAndSendOtp(User user);

    EmailVerificationOtp getLatestPendingOtp(User user);

    boolean isExpired(EmailVerificationOtp otp);

    boolean verify(User user, String rawOtp);
}
