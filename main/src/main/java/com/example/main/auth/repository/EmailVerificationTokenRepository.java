package com.example.main.auth.repository;

import com.example.main.auth.entity.EmailVerificationToken;
import com.example.main.auth.entity.User;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface EmailVerificationTokenRepository extends JpaRepository<EmailVerificationToken, UUID> {

    Optional<EmailVerificationToken> findTopByUserEmailIgnoreCaseAndCodeAndUsedAtIsNullOrderByCreateDateDesc(String email, String code);

    Optional<EmailVerificationToken> findTopByUserEmailIgnoreCaseAndUsedAtIsNullOrderByCreateDateDesc(String email);

    void deleteAllByUserAndUsedAtIsNull(User user);
}