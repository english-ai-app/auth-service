package com.EnglishApp.auth_service.service.impl;

import com.EnglishApp.auth_service.common.DataUtil;
import com.EnglishApp.auth_service.service.MailService;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;

@Slf4j
@Service("mailService")
@RequiredArgsConstructor
public class MailServiceImpl implements MailService {
    private final ObjectProvider<JavaMailSender> mailSenderProvider;

    @Value("${spring.mail.properties.mail.from:${spring.mail.username:}}")
    private String from;

    @Override
    public void sendVerificationOtp(String email, String otp) {
        JavaMailSender mailSender = mailSenderProvider.getIfAvailable();

        if (mailSender == null) {
            log.info("email_otp_dev_fallback email={} otp={}", email, otp);
            return;
        }

        SimpleMailMessage message = new SimpleMailMessage();
        if (DataUtil.hasText(from)) {
            message.setFrom(from);
        }
        message.setTo(email);
        message.setSubject("English App verification code");
        message.setText("Your verification code is " + otp + ". It expires in 5 minutes.");
        mailSender.send(message);
    }
}
