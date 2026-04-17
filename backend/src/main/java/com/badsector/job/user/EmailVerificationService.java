package com.badsector.job.user;

import com.badsector.job.common.exception.ConflictException;
import com.badsector.job.common.exception.ForbiddenException;
import com.badsector.job.common.exception.ResourceNotFoundException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class EmailVerificationService {

    private final JavaMailSender mailSender;
    private final UserRepository userRepository;
    private final StringRedisTemplate redisTemplate;

    @Value("${spring.mail.username:noreply@localhost}")
    private String fromEmail;

    @Value("${app.base-url}")
    private String baseUrl;

    private static final String VERIFY_PREFIX  = "email_verification:";
    private static final String RESEND_PREFIX  = "email_verification_resend:";
    private static final Duration TOKEN_TTL    = Duration.ofHours(24);
    private static final Duration RESEND_TTL   = Duration.ofMinutes(5);

    public void sendVerificationEmail(User user) {
        String token = UUID.randomUUID().toString();
        redisTemplate.opsForValue().set(VERIFY_PREFIX + token, user.getEmail(), TOKEN_TTL);
        String link = baseUrl + "/api/auth/verify?token=" + token;
        sendEmail(user.getEmail(), buildEmailHtml(user.getEmail(), link));
        log.info("Verification email sent to {}", maskEmail(user.getEmail()));
    }

    @Transactional
    public void verifyEmail(String token) {
        String email = redisTemplate.opsForValue().get(VERIFY_PREFIX + token);
        if (email == null) {
            throw new ForbiddenException("Doğrulama bağlantısı geçersiz veya süresi dolmuş.");
        }

        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new ResourceNotFoundException("Kullanıcı bulunamadı."));

        if (user.getStatus() == UserStatus.ACTIVE) {
            throw new ConflictException("Hesap zaten doğrulanmış.");
        }

        user.setStatus(UserStatus.ACTIVE);
        userRepository.save(user);
        redisTemplate.delete(VERIFY_PREFIX + token);
        log.info("Email verified for {}", maskEmail(email));
    }

    public void resendVerification(String email) {
        String resendKey = RESEND_PREFIX + email;
        if (Boolean.TRUE.equals(redisTemplate.hasKey(resendKey))) {
            throw new ForbiddenException("Doğrulama emaili en fazla 5 dakikada bir gönderilebilir.");
        }

        userRepository.findByEmail(email)
                .filter(u -> u.getStatus() == UserStatus.PENDING_VERIFICATION)
                .ifPresent(u -> {
                    redisTemplate.opsForValue().set(resendKey, "1", RESEND_TTL);
                    sendVerificationEmail(u);
                });
    }

    private void sendEmail(String to, String htmlContent) {
        try {
            var message = mailSender.createMimeMessage();
            var helper = new MimeMessageHelper(message, true, "UTF-8");
            helper.setFrom(fromEmail);
            helper.setTo(to);
            helper.setSubject("Hesabınızı Doğrulayın");
            helper.setText(htmlContent, true);
            mailSender.send(message);
        } catch (Exception e) {
            log.error("Email gönderilemedi: {}", maskEmail(to), e);
            throw new RuntimeException("Email gönderilemedi. Lütfen daha sonra tekrar deneyin.");
        }
    }

    private String maskEmail(String email) {
        int atIndex = email.indexOf('@');
        if (atIndex <= 1) return "***@***";
        return email.charAt(0) + "***" + email.substring(atIndex);
    }

    private String buildEmailHtml(String email, String link) {
        return """
                <!DOCTYPE html>
                <html>
                <body style="font-family: Arial, sans-serif; background:#f4f4f4; padding:20px;">
                  <div style="max-width:520px; margin:auto; background:#fff; border-radius:8px; padding:32px;">
                    <h2 style="color:#1a1a2e;">Hesabınızı Doğrulayın</h2>
                    <p>Merhaba,</p>
                    <p><strong>%s</strong> adresiyle oluşturduğunuz hesabı doğrulamak için aşağıdaki butona tıklayın.</p>
                    <div style="text-align:center; margin:32px 0;">
                      <a href="%s"
                         style="background:#4f46e5; color:#fff; padding:14px 28px;
                                border-radius:6px; text-decoration:none; font-weight:bold;">
                        Hesabı Doğrula
                      </a>
                    </div>
                    <p style="color:#888; font-size:13px;">Bu bağlantı 24 saat geçerlidir.</p>
                    <p style="color:#888; font-size:13px;">Eğer bu hesabı siz oluşturmadıysanız bu emaili görmezden gelebilirsiniz.</p>
                  </div>
                </body>
                </html>
                """.formatted(email, link);
    }
}
