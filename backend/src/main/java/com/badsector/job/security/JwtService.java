package com.badsector.job.security;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.util.Date;
import java.util.function.Function;
import java.util.List;

@Service
@RequiredArgsConstructor
public class JwtService {

    private final JwtKeyProvider jwtKeyProvider;
    private final StringRedisTemplate redisTemplate;

    @Value("${app.jwt.access-token-expiration-ms:900000}")
    private long accessTokenExpirationMs;

    @Value("${app.jwt.issuer:badsector-job}")
    private String issuer;

    @Value("${app.jwt.audience:job-app}")
    private String audience;

    private static final String BLACKLIST_PREFIX = "jwt_blacklist:";

    public String generateToken(UserDetails userDetails) {
        return Jwts.builder()
                .subject(userDetails.getUsername())
                .issuer(issuer)
                .audience().add(audience).and()
                .issuedAt(new Date())
                .expiration(new Date(System.currentTimeMillis() + accessTokenExpirationMs))
                .signWith(jwtKeyProvider.getPrivateKey(), Jwts.SIG.RS256)
                .compact();
    }

    public boolean isTokenValid(String token, UserDetails userDetails) {
        String tokenIssuer = extractClaim(token, Claims::getIssuer);
        return extractUsername(token).equals(userDetails.getUsername())
                && !isTokenExpired(token)
                && issuer.equals(tokenIssuer);
    }

    public String extractUsername(String token) {
        return extractClaim(token, Claims::getSubject);
    }

    public void blacklistToken(String token) {
        Duration ttl = getRemainingExpiration(token);
        if (!ttl.isZero() && !ttl.isNegative()) {
            redisTemplate.opsForValue().set(BLACKLIST_PREFIX + token, "1", ttl);
        }
    }

    public boolean isTokenBlacklisted(String token) {
        return Boolean.TRUE.equals(redisTemplate.hasKey(BLACKLIST_PREFIX + token));
    }

    public Duration getRemainingExpiration(String token) {
        Date expiration = extractClaim(token, Claims::getExpiration);
        long remainingMs = expiration.getTime() - System.currentTimeMillis();
        return Duration.ofMillis(Math.max(0, remainingMs));
    }

    private boolean isTokenExpired(String token) {
        return extractClaim(token, Claims::getExpiration).before(new Date());
    }

    private <T> T extractClaim(String token, Function<Claims, T> claimsResolver) {
        Claims claims = Jwts.parser()
                .verifyWith(jwtKeyProvider.getPublicKey())
                .build()
                .parseSignedClaims(token)
                .getPayload();
        return claimsResolver.apply(claims);
    }
}
