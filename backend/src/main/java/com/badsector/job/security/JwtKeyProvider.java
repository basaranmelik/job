package com.badsector.job.security;

import jakarta.annotation.PostConstruct;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.security.*;
import java.security.spec.PKCS8EncodedKeySpec;
import java.security.spec.X509EncodedKeySpec;
import java.util.Base64;

@Slf4j
@Component
public class JwtKeyProvider {

    @Value("${app.jwt.private-key:}")
    private String privateKeyBase64;

    @Value("${app.jwt.public-key:}")
    private String publicKeyBase64;

    private KeyPair keyPair;

    @PostConstruct
    public void init() throws Exception {
        if (!privateKeyBase64.isBlank() && !publicKeyBase64.isBlank()) {
            PrivateKey privateKey = loadPrivateKey(privateKeyBase64);
            PublicKey publicKey = loadPublicKey(publicKeyBase64);
            this.keyPair = new KeyPair(publicKey, privateKey);
            log.info("JWT RSA key pair loaded from configuration.");
        } else {
            KeyPairGenerator generator = KeyPairGenerator.getInstance("RSA");
            generator.initialize(2048);
            this.keyPair = generator.generateKeyPair();
            log.warn("JWT RSA keys not configured — temporary keys generated (tokens invalidated on restart).");
            log.warn("Add to .env to make persistent:");
            log.warn("APP_JWT_PRIVATE_KEY={}", Base64.getEncoder().encodeToString(keyPair.getPrivate().getEncoded()));
            log.warn("APP_JWT_PUBLIC_KEY={}", Base64.getEncoder().encodeToString(keyPair.getPublic().getEncoded()));
        }
    }

    public PrivateKey getPrivateKey() {
        return keyPair.getPrivate();
    }

    public PublicKey getPublicKey() {
        return keyPair.getPublic();
    }

    private PrivateKey loadPrivateKey(String base64) throws Exception {
        byte[] keyBytes = Base64.getDecoder().decode(base64);
        return KeyFactory.getInstance("RSA").generatePrivate(new PKCS8EncodedKeySpec(keyBytes));
    }

    private PublicKey loadPublicKey(String base64) throws Exception {
        byte[] keyBytes = Base64.getDecoder().decode(base64);
        return KeyFactory.getInstance("RSA").generatePublic(new X509EncodedKeySpec(keyBytes));
    }
}
