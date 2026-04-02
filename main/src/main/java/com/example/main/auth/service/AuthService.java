package com.example.main.auth.service;

import com.example.main.auth.dto.AuthTokensResponse;
import com.example.main.auth.dto.LoginRequest;
import com.example.main.auth.dto.LogoutRequest;
import com.example.main.auth.dto.RefreshTokenRequest;
import com.example.main.auth.dto.RegisterRequest;
import com.example.main.auth.dto.ResendVerificationRequest;
import com.example.main.auth.dto.UserProfileResponse;
import com.example.main.auth.dto.VerifyEmailRequest;
import com.example.main.auth.entity.EmailVerificationToken;
import com.example.main.auth.entity.RefreshToken;
import com.example.main.auth.entity.User;
import com.example.main.auth.enums.AuthProvider;
import com.example.main.auth.enums.RoleType;
import com.example.main.auth.enums.TokenType;
import com.example.main.auth.enums.UserLevel;
import com.example.main.auth.enums.UserStatus;
import com.example.main.auth.repository.EmailVerificationTokenRepository;
import com.example.main.auth.repository.RefreshTokenRepository;
import com.example.main.auth.repository.UserRepository;
import com.example.main.auth.security.AuthenticatedUser;
import com.example.main.auth.security.CustomUserDetailsService;
import com.example.main.auth.security.JwtService;
import com.example.main.auth.security.RedisTokenBlacklistService;
import com.example.main.common.exception.ApiException;
import com.example.main.payloads.ApiResponse;
import io.jsonwebtoken.JwtException;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.security.SecureRandom;
import java.time.Instant;
import java.util.HashSet;
import java.util.Set;

@Service
@RequiredArgsConstructor
public class AuthService {

    private final UserRepository userRepository;
    private final EmailVerificationTokenRepository emailVerificationTokenRepository;
    private final RefreshTokenRepository refreshTokenRepository;
    private final PasswordEncoder passwordEncoder;
    private final AuthenticationManager authenticationManager;
    private final JwtService jwtService;
    private final RedisTokenBlacklistService redisTokenBlacklistService;
    private final EmailService emailService;
    private final CustomUserDetailsService customUserDetailsService;
    private final SecureRandom secureRandom = new SecureRandom();

    @Value("${app.auth.verification-code-expiration-minutes}")
    private long verificationCodeExpirationMinutes;

    @Value("${app.auth.password-pattern}")
    private String passwordPattern;

    @Value("${app.auth.access-expiration-millis}")
    private long accessExpirationMillis;

    @Value("${app.auth.refresh-expiration-millis}")
    private long refreshExpirationMillis;

    @Transactional
    public ApiResponse register(RegisterRequest request) {
        String email = normalizeEmail(request.email());
        validatePassword(request.password(), request.confirmPassword());

        if (userRepository.existsByEmailIgnoreCase(email)) {
            throw new ApiException("Bu email bilan foydalanuvchi allaqachon mavjud");
        }

        User user = userRepository.save(User.builder()
                .firstName(request.firstName().trim())
                .lastName(request.lastName().trim())
                .email(email)
                .password(passwordEncoder.encode(request.password()))
                .verified(false)
                .level(UserLevel.A1)
                .authProvider(AuthProvider.LOCAL)
                .status(UserStatus.PENDING_VERIFICATION)
                .roles(new HashSet<>(Set.of(RoleType.USER)))
                .build());

        issueVerificationCode(user);
        return ApiResponse.success("Ro'yxatdan o'tish muvaffaqiyatli. Emailga yuborilgan 6 xonali kodni tasdiqlang.", toUserProfile(user));
    }

    @Transactional
    public ApiResponse verifyEmail(VerifyEmailRequest request) {
        EmailVerificationToken token = emailVerificationTokenRepository
                .findTopByUserEmailIgnoreCaseAndCodeAndUsedAtIsNullOrderByCreateDateDesc(normalizeEmail(request.email()), request.code())
                .orElseThrow(() -> new ApiException("Tasdiqlash kodi noto'g'ri"));

        if (token.getExpiresAt().isBefore(Instant.now())) {
            throw new ApiException("Tasdiqlash kodi muddati tugagan");
        }

        token.setUsedAt(Instant.now());
        emailVerificationTokenRepository.save(token);

        User user = token.getUser();
        user.setVerified(true);
        user.setStatus(UserStatus.ACTIVE);
        userRepository.save(user);

        return ApiResponse.success("Email muvaffaqiyatli tasdiqlandi", issueTokens(user));
    }

    @Transactional
    public ApiResponse resendVerificationCode(ResendVerificationRequest request) {
        User user = customUserDetailsService.loadDomainUserByEmail(normalizeEmail(request.email()));
        if (user.isVerified()) {
            throw new ApiException("Email allaqachon tasdiqlangan");
        }

        issueVerificationCode(user);
        return ApiResponse.success("Yangi tasdiqlash kodi yuborildi");
    }

    @Transactional
    public ApiResponse login(LoginRequest request) {
        User user = customUserDetailsService.loadDomainUserByEmail(normalizeEmail(request.email()));
        if (!user.isVerified()) {
            throw new ApiException("Avval emailni tasdiqlang");
        }
        if (user.getStatus() == UserStatus.BLOCKED) {
            throw new ApiException("Hisob bloklangan");
        }

        try {
            authenticationManager.authenticate(
                    new UsernamePasswordAuthenticationToken(normalizeEmail(request.email()), request.password())
            );
        } catch (BadCredentialsException exception) {
            throw exception;
        }

        return ApiResponse.success("Tizimga kirish muvaffaqiyatli", issueTokens(user));
    }

    @Transactional
    public ApiResponse refreshToken(RefreshTokenRequest request) {
        String refreshToken = request.refreshToken();
        try {
            if (jwtService.extractTokenType(refreshToken) != TokenType.REFRESH) {
                throw new ApiException("Yuborilgan token refresh token emas");
            }

            String tokenId = jwtService.extractTokenId(refreshToken);
            if (redisTokenBlacklistService.isBlacklisted(tokenId)) {
                throw new ApiException("Refresh token bekor qilingan");
            }

            RefreshToken storedToken = refreshTokenRepository.findByTokenIdAndRevokedAtIsNull(tokenId)
                    .orElseThrow(() -> new ApiException("Refresh token topilmadi yoki bekor qilingan"));

            if (storedToken.getExpiresAt().isBefore(Instant.now())) {
                throw new ApiException("Refresh token muddati tugagan");
            }

            User user = storedToken.getUser();
            revokeStoredRefreshToken(storedToken, jwtService.extractExpiration(refreshToken));
            return ApiResponse.success("Tokenlar yangilandi", issueTokens(user));
        } catch (JwtException | IllegalArgumentException exception) {
            throw new ApiException("Refresh token noto'g'ri yoki yaroqsiz");
        }
    }

    @Transactional
    public ApiResponse logout(LogoutRequest request) {
        try {
            String tokenId = jwtService.extractTokenId(request.refreshToken());
            Instant expiresAt = jwtService.extractExpiration(request.refreshToken());
            refreshTokenRepository.findByTokenIdAndRevokedAtIsNull(tokenId)
                    .ifPresent(token -> revokeStoredRefreshToken(token, expiresAt));
            return ApiResponse.success("Tizimdan chiqish muvaffaqiyatli");
        } catch (JwtException | IllegalArgumentException exception) {
            throw new ApiException("Refresh token noto'g'ri yoki yaroqsiz");
        }
    }

    @Transactional(readOnly = true)
    public ApiResponse me(AuthenticatedUser authenticatedUser) {
        User user = customUserDetailsService.loadDomainUserById(authenticatedUser.getUser().getId());
        return ApiResponse.success("Foydalanuvchi ma'lumotlari", toUserProfile(user));
    }

    private void issueVerificationCode(User user) {
        emailVerificationTokenRepository.deleteAllByUserAndUsedAtIsNull(user);

        String code = String.format("%06d", secureRandom.nextInt(1_000_000));
        EmailVerificationToken verificationToken = EmailVerificationToken.builder()
                .user(user)
                .code(code)
                .expiresAt(Instant.now().plusSeconds(verificationCodeExpirationMinutes * 60))
                .build();

        emailVerificationTokenRepository.save(verificationToken);
        emailService.sendVerificationCode(
                user.getEmail(),
                user.getFirstName() + " " + user.getLastName(),
                code,
                verificationCodeExpirationMinutes
        );
    }

    private AuthTokensResponse issueTokens(User user) {
        String accessToken = jwtService.generateAccessToken(user);
        String refreshToken = jwtService.generateRefreshToken(user);

        RefreshToken token = RefreshToken.builder()
                .tokenId(jwtService.extractTokenId(refreshToken))
                .user(user)
                .expiresAt(jwtService.extractExpiration(refreshToken))
                .build();
        refreshTokenRepository.save(token);

        return new AuthTokensResponse(
                accessToken,
                refreshToken,
                "Bearer",
                accessExpirationMillis,
                refreshExpirationMillis,
                toUserProfile(user)
        );
    }

    private void revokeStoredRefreshToken(RefreshToken storedToken, Instant expiresAt) {
        storedToken.setRevokedAt(Instant.now());
        refreshTokenRepository.save(storedToken);
        redisTokenBlacklistService.blacklist(storedToken.getTokenId(), expiresAt);
    }

    private void validatePassword(String password, String confirmPassword) {
        if (!password.equals(confirmPassword)) {
            throw new ApiException("Parollar bir xil emas");
        }
        if (!password.matches(passwordPattern)) {
            throw new ApiException("Parol kamida 8 ta belgi, katta-kichik harf, raqam va maxsus belgidan iborat bo'lishi kerak");
        }
    }

    private String normalizeEmail(String email) {
        return email.trim().toLowerCase();
    }

    private UserProfileResponse toUserProfile(User user) {
        return new UserProfileResponse(
                user.getId(),
                user.getFirstName(),
                user.getLastName(),
                user.getEmail(),
                user.isVerified(),
                user.getLevel(),
                user.getAuthProvider(),
                user.getStatus(),
                user.getRoles(),
                user.getCreateDate()
        );
    }
}