
package com.jobtracker.unit;

import com.jobtracker.auth.*;
import com.jobtracker.auth.AuthDtos.*;
import com.jobtracker.common.exception.ApiException;
import com.jobtracker.common.exception.BusinessRuleViolationException;
import com.jobtracker.common.exception.ResourceNotFoundException;
import com.jobtracker.common.service.EmailService;
import com.jobtracker.common.service.RateLimitService;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.Duration;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AuthServiceTest {

    @Mock
    private UserRepository userRepository;

    @Mock
    private JwtService jwtService;

    @Mock
    private PasswordEncoder encoder;

    @Mock
    private EmailService emailService;

    @Mock
    private VerificationTokenRepository verificationTokenRepository;

    @Mock
    private RateLimitService rateLimitService;

    @InjectMocks
    private AuthService authService;

    private User user;
    private UUID userId;

    @BeforeEach
    void setUp() {
        userId = UUID.randomUUID();

        user = mock(User.class);

        lenient().when(user.getId()).thenReturn(userId);
        lenient().when(user.getEmail()).thenReturn("test@example.com");
        lenient().when(user.getPasswordHash()).thenReturn("encoded-password");
        lenient().when(user.getIsVerified()).thenReturn(false);

        ReflectionTestUtils.setField(
                authService,
                "tokenExpirationMinutes",
                Duration.ofMinutes(5)
        );
    }

    // ==========================================
    // REGISTRATION TESTS
    // ==========================================

    @Test
    void register_shouldRegisterUserSuccessfully() {

        RegisterRequest request = new RegisterRequest(
                "John",
                "Doe",
                "test@example.com",
                "Password@123"
        );

        when(userRepository.existsByEmail(request.email()))
                .thenReturn(false);

        when(encoder.encode(request.password()))
                .thenReturn("encoded-password");

        when(userRepository.save(any(User.class)))
                .thenReturn(user);

        authService.register(request);

        verify(userRepository).existsByEmail(request.email());
        verify(encoder).encode(request.password());
        verify(userRepository).save(any(User.class));

        verify(verificationTokenRepository)
                .save(any(VerificationToken.class));

        verify(emailService).sendVerificationEmail(
                eq(request.email()),
                anyString()
        );

        verify(rateLimitService, times(1))
                .checkRegistrationRateLimit(request.email());
    }

    @Test
    void register_shouldThrowExceptionWhenEmailAlreadyExists() {

        RegisterRequest request = new RegisterRequest(
                "John",
                "Doe",
                "test@example.com",
                "Password@123"
        );

        when(userRepository.existsByEmail(request.email()))
                .thenReturn(true);

        assertThrows(
                ApiException.class,
                () -> authService.register(request)
        );

        verify(userRepository, never()).save(any(User.class));

        verify(emailService, never())
                .sendVerificationEmail(anyString(), anyString());
    }

    @Test
    void register_shouldHashPasswordBeforeSaving() {

        RegisterRequest request = new RegisterRequest(
                "John",
                "Doe",
                "test@example.com",
                "Password@123"
        );

        when(userRepository.existsByEmail(request.email()))
                .thenReturn(false);

        when(encoder.encode(request.password()))
                .thenReturn("hashed-password");

        when(userRepository.save(any(User.class)))
                .thenReturn(user);

        ArgumentCaptor<User> userCaptor =
                ArgumentCaptor.forClass(User.class);

        authService.register(request);

        verify(userRepository).save(userCaptor.capture());

        User savedUser = userCaptor.getValue();

        assertEquals("hashed-password", savedUser.getPasswordHash());
        assertEquals("test@example.com", savedUser.getEmail());
        assertEquals(AccountStatus.PENDING, savedUser.getStatus());
        assertFalse(savedUser.getIsVerified());
    }

    @Test
    void register_shouldCheckRegistrationRateLimit() {

        RegisterRequest request = new RegisterRequest(
                "John",
                "Doe",
                "test@example.com",
                "Password@123"
        );

        when(userRepository.existsByEmail(request.email()))
                .thenReturn(false);

        when(encoder.encode(request.password()))
                .thenReturn("encoded-password");

        when(userRepository.save(any(User.class)))
                .thenReturn(user);

        authService.register(request);

        verify(rateLimitService, times(1))
                .checkRegistrationRateLimit(request.email());
    }

    // ==========================================
    // EMAIL VERIFICATION TESTS
    // ==========================================

    @Test
    void verifyEmail_shouldVerifyUserSuccessfully() {

        String token = "valid-verification-token";

        VerificationToken verificationToken =
                mock(VerificationToken.class);

        when(verificationTokenRepository.findByTokenHashWithUser(token))
                .thenReturn(Optional.of(verificationToken));

        when(verificationToken.isExpired())
                .thenReturn(false);

        when(verificationToken.getUser())
                .thenReturn(user);

        authService.verifyEmail(token);

        verify(user).setIsVerified(true);
        verify(user).setStatus(AccountStatus.ACTIVE);
        verify(userRepository).save(user);

        verify(verificationTokenRepository)
                .delete(verificationToken);
    }

    @Test
    void verifyEmail_shouldThrowExceptionForInvalidToken() {

        String token = "invalid-token";

        when(verificationTokenRepository.findByTokenHashWithUser(token))
                .thenReturn(Optional.empty());

        assertThrows(
                ResourceNotFoundException.class,
                () -> authService.verifyEmail(token)
        );

        verify(userRepository, never()).save(any(User.class));
    }

    @Test
    void verifyEmail_shouldThrowExceptionForExpiredToken() {

        String token = "expired-token";

        VerificationToken verificationToken =
                mock(VerificationToken.class);

        when(verificationTokenRepository.findByTokenHashWithUser(token))
                .thenReturn(Optional.of(verificationToken));

        when(verificationToken.isExpired())
                .thenReturn(true);

        assertThrows(
                BusinessRuleViolationException.class,
                () -> authService.verifyEmail(token)
        );

        verify(verificationTokenRepository)
                .delete(verificationToken);

        verify(userRepository, never()).save(any(User.class));
    }

    // ==========================================
    // RESEND VERIFICATION EMAIL TESTS
    // ==========================================

    @Test
    void resendVerificationEmail_shouldSendNewVerificationEmail() {

        String email = "test@example.com";

        when(userRepository.findByEmail(email))
                .thenReturn(Optional.of(user));

        when(user.getIsVerified()).thenReturn(false);

        authService.resendVerificationEmail(email);

        verify(verificationTokenRepository).flush();

        verify(verificationTokenRepository)
                .deleteByUserId(userId);

        verify(verificationTokenRepository)
                .save(any(VerificationToken.class));

        verify(emailService).sendVerificationEmail(
                eq(email),
                anyString()
        );
    }

    @Test
    void resendVerificationEmail_shouldThrowExceptionWhenUserNotFound() {

        String email = "unknown@example.com";

        when(userRepository.findByEmail(email))
                .thenReturn(Optional.empty());

        assertThrows(
                ResourceNotFoundException.class,
                () -> authService.resendVerificationEmail(email)
        );

        verify(emailService, never())
                .sendVerificationEmail(anyString(), anyString());
    }

    @Test
    void resendVerificationEmail_shouldRejectAlreadyVerifiedUser() {

        String email = "test@example.com";

        when(userRepository.findByEmail(email))
                .thenReturn(Optional.of(user));

        when(user.getIsVerified()).thenReturn(true);

        assertThrows(
                IllegalStateException.class,
                () -> authService.resendVerificationEmail(email)
        );

        verify(emailService, never())
                .sendVerificationEmail(anyString(), anyString());

        verify(verificationTokenRepository, never())
                .deleteByUserId(any(UUID.class));
    }

    // ==========================================
    // LOGIN TESTS
    // ==========================================

    @Test
    void login_shouldReturnAuthResponseForValidCredentials() {

        LoginRequest request = new LoginRequest(
                "test@example.com",
                "Password@123"
        );

        when(userRepository.findByEmail(request.email()))
                .thenReturn(Optional.of(user));

        when(user.getIsVerified()).thenReturn(true);

        when(encoder.matches(
                request.password(),
                user.getPasswordHash()
        )).thenReturn(true);

        when(jwtService.generate(any(AuthPrincipal.class)))
                .thenReturn("mock-jwt-token");

        when(jwtService.expirySeconds())
                .thenReturn(300L);

        AuthResponse response = authService.login(request);

        assertNotNull(response);
        assertEquals("mock-jwt-token", response.accessToken());
        assertEquals("Bearer", response.tokenType());
        assertEquals(300L, response.expiresInSeconds());
        assertEquals(userId, response.userId());
        assertEquals("test@example.com", response.email());

        verify(rateLimitService)
                .checkLoginRateLimit(request.email());

        verify(rateLimitService)
                .resetLoginRateLimit(request.email());
    }

    @Test
    void login_shouldThrowExceptionWhenUserNotFound() {

        LoginRequest request = new LoginRequest(
                "unknown@example.com",
                "Password@123"
        );

        when(userRepository.findByEmail(request.email()))
                .thenReturn(Optional.empty());

        assertThrows(
                ResourceNotFoundException.class,
                () -> authService.login(request)
        );

        verify(jwtService, never())
                .generate(any(AuthPrincipal.class));
    }

    @Test
    void login_shouldThrowExceptionForInvalidPassword() {

        LoginRequest request = new LoginRequest(
                "test@example.com",
                "WrongPassword"
        );

        when(userRepository.findByEmail(request.email()))
                .thenReturn(Optional.of(user));

        when(user.getIsVerified()).thenReturn(true);

        when(encoder.matches(
                request.password(),
                user.getPasswordHash()
        )).thenReturn(false);

        assertThrows(
                BadCredentialsException.class,
                () -> authService.login(request)
        );

        verify(jwtService, never())
                .generate(any(AuthPrincipal.class));

        verify(rateLimitService, never())
                .resetLoginRateLimit(anyString());
    }

    @Test
    void login_shouldCheckLoginRateLimit() {

        LoginRequest request = new LoginRequest(
                "test@example.com",
                "Password@123"
        );

        when(userRepository.findByEmail(request.email()))
                .thenReturn(Optional.of(user));

        when(user.getIsVerified()).thenReturn(true);

        when(encoder.matches(
                request.password(),
                user.getPasswordHash()
        )).thenReturn(false);

        assertThrows(
                BadCredentialsException.class,
                () -> authService.login(request)
        );

        verify(rateLimitService)
                .checkLoginRateLimit(request.email());

        verify(rateLimitService, never())
                .resetLoginRateLimit(anyString());

        verify(jwtService, never())
                .generate(any(AuthPrincipal.class));
    }

    @Test
    void login_shouldRejectUnverifiedUser() {

        LoginRequest request = new LoginRequest(
                "test@example.com",
                "Password@123"
        );

        when(userRepository.findByEmail(request.email()))
                .thenReturn(Optional.of(user));

        when(user.getIsVerified()).thenReturn(false);

        assertThrows(
                BusinessRuleViolationException.class,
                () -> authService.login(request)
        );

        verify(encoder, never())
                .matches(anyString(), anyString());

        verify(jwtService, never())
                .generate(any(AuthPrincipal.class));
    }
}
