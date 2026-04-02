package com.example.main.auth.service;

import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class EmailService {

    private final JavaMailSender mailSender;

    @Value("${MAIL_FROM_MAIN_SYSTEM:no-reply@fluently.uz}")
    private String fromAddress;

    public void sendVerificationCode(String to, String fullName, String code, long expirationMinutes) {
        SimpleMailMessage message = new SimpleMailMessage();
        message.setFrom(fromAddress);
        message.setTo(to);
        message.setSubject("Fluently LC email verification");
        message.setText("Salom " + fullName + ",\n\nTasdiqlash kodi: " + code
                + "\nKod amal qilish muddati: " + expirationMinutes + " daqiqa.\n\nFluently LC");
        mailSender.send(message);
    }
}