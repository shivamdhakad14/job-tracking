package com.jobtracker.auth;

import com.jobtracker.common.exception.ApiException;
import com.jobtracker.common.exception.BusinessRuleViolationException;
import com.jobtracker.common.exception.ResourceNotFoundException;
import com.jobtracker.common.service.EmailService;
import com.jobtracker.common.service.RateLimitService;
import lombok.AllArgsConstructor;
import lombok.NoArgsConstructor;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import com.jobtracker.auth.AuthDtos.*;

import java.security.SecureRandom;
import java.time.Duration;
import java.time.Instant;
import java.util.Base64;

@Service
@RequiredArgsConstructor
public class AuthService {

    private final UserRepository userRepository;
    private final JwtService jwtService;
    private final PasswordEncoder encoder;
    private final EmailService emailService;
    private final VerificationTokenRepository verificationTokenRepository;
    private final RateLimitService rateLimitService;

    private static final SecureRandom SECURE_RANDOM = new SecureRandom();
    private static final Base64.Encoder BASE64_ENCODER = Base64.getUrlEncoder().withoutPadding();

    @Value("${token.expiration-minutes:5m}")
    private Duration tokenExpirationMinutes;

    @Transactional
    public void register(AuthDtos.RegisterRequest request) {

        if (userRepository.existsByEmail(request.email())) {
            throw new ApiException(HttpStatus.CONFLICT, "Email is already registered");
        }

        rateLimitService.checkRegistrationRateLimit(request.email());

        User user = User.builder()
                .firstName(request.firstName())
                .lastName(request.lastName())
                .email(request.email())
                .passwordHash(encoder.encode(request.password()))
                .isVerified(false)
                .status(AccountStatus.PENDING)
                .build();

        User save = userRepository.save(user);
        generateAndSendVerificationToken(save);
    }

    @Transactional
    public void verifyEmail(String token) {
        VerificationToken verificationToken = verificationTokenRepository.findByTokenHashWithUser(token)
                .orElseThrow(() -> new ResourceNotFoundException("Invalid verification token."));

        rateLimitService.checkEmailVerificationRateLimit(token);

        if (verificationToken.isExpired()) {
            verificationTokenRepository.delete(verificationToken);
            throw new BusinessRuleViolationException("Verification link has expired. Please request a new one.",
                    HttpStatus.BAD_REQUEST.toString());
        }

        User user = verificationToken.getUser();
        user.setIsVerified(true);
        user.setStatus(AccountStatus.ACTIVE);
        userRepository.save(user);
        verificationTokenRepository.delete(verificationToken);
    }

    @Transactional
    public void resendVerificationEmail(String email) {
        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new ResourceNotFoundException("User not found."));

        rateLimitService.checkResendEmailVerificationRateLimit(email);

        if (user.getIsVerified()) {
            throw new IllegalStateException("Account is already verified.");
        }

        verificationTokenRepository.flush();
        verificationTokenRepository.deleteByUserId(user.getId());
        generateAndSendVerificationToken(user);
    }

    @Transactional(readOnly = true)
    public AuthResponse login(LoginRequest request) {

        User user = userRepository.findByEmail(request.email())
                .orElseThrow(() -> new ResourceNotFoundException("user not found"));

        if (!user.getIsVerified()) {
            throw new BusinessRuleViolationException(
                    "Please verify your email before logging in.",
                    HttpStatus.FORBIDDEN.toString()
            );
        }

        rateLimitService.checkLoginRateLimit(request.email());

        if (!encoder.matches(request.password(), user.getPasswordHash())) {
            throw new BadCredentialsException("Invalid username or password");
        }

        return respond(user);
    }


    private AuthResponse respond(User user) {
        rateLimitService.resetLoginRateLimit(user.getEmail());
        AuthDtos.AuthPrincipal principal = new AuthDtos.AuthPrincipal(user.getId(), user.getEmail());
        return new AuthDtos.AuthResponse(jwtService.generate(principal), "Bearer", jwtService.expirySeconds(),
                 user.getId(), user.getEmail());
    }

    private void generateAndSendVerificationToken(User user) {
        byte[] randomBytes = new byte[32];
        SECURE_RANDOM.nextBytes(randomBytes);
        String token = BASE64_ENCODER.encodeToString(randomBytes);

        Instant expiresAt = Instant.now().plus(tokenExpirationMinutes);

        VerificationToken verificationToken = VerificationToken.builder()
                .tokenHash(token)
                .user(user)
                .expiresAt(expiresAt)
                .build();

        verificationTokenRepository.save(verificationToken);
        emailService.sendVerificationEmail(user.getEmail(), token);
    }

}
