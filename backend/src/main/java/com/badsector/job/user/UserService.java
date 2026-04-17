package com.badsector.job.user;

import com.badsector.job.common.exception.ConflictException;
import com.badsector.job.common.exception.ForbiddenException;
import com.badsector.job.common.exception.ResourceNotFoundException;
import com.badsector.job.company.CompanyProfile;
import com.badsector.job.company.CompanyProfileRepository;
import com.badsector.job.security.JwtService;
import com.badsector.job.security.LoginAttemptService;
import com.badsector.job.student.StudentProfile;
import com.badsector.job.student.StudentProfileRepository;
import com.badsector.job.user.dto.*;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.LockedException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class UserService {

    private final UserRepository userRepository;
    private final StudentProfileRepository studentProfileRepository;
    private final CompanyProfileRepository companyProfileRepository;
    private final RefreshTokenRepository refreshTokenRepository;
    private final JwtService jwtService;
    private final PasswordEncoder passwordEncoder;
    private final AuthenticationManager authenticationManager;
    private final LoginAttemptService loginAttemptService;
    private final EmailVerificationService emailVerificationService;

    @Value("${app.jwt.refresh-token-expiration-days:7}")
    private int refreshTokenExpirationDays;

    @Transactional
    public AuthResponse register(RegisterRequest request) {
        if (userRepository.existsByEmail(request.getEmail())) {
            throw new ConflictException("Bu email adresi zaten kullanılıyor.");
        }

        User user = new User();
        user.setEmail(request.getEmail());
        user.setPassword(passwordEncoder.encode(request.getPassword()));
        user.setPhoneNumber(request.getPhoneNumber());
        user.setRole(request.getRole());
        user.setStatus(UserStatus.PENDING_VERIFICATION);
        userRepository.save(user);

        if (request.getRole() == Role.STUDENT) {
            StudentProfile profile = new StudentProfile();
            profile.setUser(user);
            studentProfileRepository.save(profile);
        } else if (request.getRole() == Role.COMPANY) {
            CompanyProfile profile = new CompanyProfile();
            profile.setUser(user);
            companyProfileRepository.save(profile);
        }

        emailVerificationService.sendVerificationEmail(user);
        return buildAuthResponse(user);
    }

    @Transactional
    public AuthResponse login(LoginRequest request) {
        if (loginAttemptService.isBlocked(request.getEmail())) {
            throw new LockedException("Çok fazla hatalı giriş denemesi. 15 dakika sonra tekrar deneyin.");
        }

        try {
            authenticationManager.authenticate(
                    new UsernamePasswordAuthenticationToken(request.getEmail(), request.getPassword())
            );
        } catch (BadCredentialsException e) {
            loginAttemptService.loginFailed(request.getEmail());
            int remaining = loginAttemptService.getRemainingAttempts(request.getEmail());
            throw new BadCredentialsException(
                    remaining > 0
                            ? "Email veya şifre hatalı. " + remaining + " deneme hakkınız kaldı."
                            : "Email veya şifre hatalı. Hesabınız kilitlendi."
            );
        }

        loginAttemptService.loginSucceeded(request.getEmail());
        User user = userRepository.findByEmail(request.getEmail())
                .orElseThrow(() -> new ResourceNotFoundException("Kullanıcı bulunamadı."));
        return buildAuthResponse(user);
    }

    @Transactional
    public AuthResponse refresh(String refreshTokenValue) {
        RefreshToken refreshToken = refreshTokenRepository.findByToken(refreshTokenValue)
                .orElseThrow(() -> new ResourceNotFoundException("Refresh token bulunamadı."));

        if (refreshToken.isExpired()) {
            refreshTokenRepository.delete(refreshToken);
            throw new ForbiddenException("Refresh token süresi dolmuş. Yeniden giriş yapın.");
        }

        return buildAuthResponse(refreshToken.getUser());
    }

    @Transactional
    public void logout(String email, String accessToken) {
        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new ResourceNotFoundException("Kullanıcı bulunamadı."));
        jwtService.blacklistToken(accessToken);
        refreshTokenRepository.deleteByUser(user);
    }

    public UserResponse getCurrentUser(String email) {
        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new ResourceNotFoundException("Kullanıcı bulunamadı."));
        return toResponse(user);
    }

    @Transactional
    public void changePassword(String email, String oldPassword, String newPassword, String currentAccessToken) {
        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new ResourceNotFoundException("Kullanıcı bulunamadı."));
        if (!passwordEncoder.matches(oldPassword, user.getPassword())) {
            throw new IllegalArgumentException("Mevcut şifre hatalı.");
        }
        user.setPassword(passwordEncoder.encode(newPassword));
        userRepository.save(user);
        jwtService.blacklistToken(currentAccessToken);
        refreshTokenRepository.deleteByUser(user);
    }

    private AuthResponse buildAuthResponse(User user) {
        String accessToken = jwtService.generateToken(user);
        RefreshToken refreshToken = issueRefreshToken(user);
        return new AuthResponse(accessToken, refreshToken.getToken(), user.getEmail(), user.getRole());
    }

    private RefreshToken issueRefreshToken(User user) {
        refreshTokenRepository.deleteByUser(user);
        RefreshToken token = new RefreshToken();
        token.setToken(UUID.randomUUID().toString());
        token.setUser(user);
        token.setExpiresAt(LocalDateTime.now().plusDays(refreshTokenExpirationDays));
        return refreshTokenRepository.save(token);
    }

    private UserResponse toResponse(User user) {
        return new UserResponse(
                user.getId(),
                user.getEmail(),
                user.getPhoneNumber(),
                user.getRole(),
                user.getStatus(),
                user.getCreatedAt()
        );
    }
}
