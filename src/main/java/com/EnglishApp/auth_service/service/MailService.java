package com.EnglishApp.auth_service.service;

public interface MailService {
    void sendVerificationOtp(String email, String otp);
}
