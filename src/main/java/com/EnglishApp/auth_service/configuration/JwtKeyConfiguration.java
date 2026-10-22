package com.EnglishApp.auth_service.configuration;

import com.nimbusds.jose.jwk.JWKSet;
import com.nimbusds.jose.jwk.RSAKey;
import com.nimbusds.jose.jwk.source.ImmutableJWKSet;
import com.nimbusds.jose.jwk.source.JWKSource;
import com.nimbusds.jose.proc.SecurityContext;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.security.oauth2.jwt.NimbusJwtEncoder;

import java.security.KeyPair;
import java.security.KeyPairGenerator;
import java.security.KeyFactory;
import java.security.Signature;
import java.security.spec.PKCS8EncodedKeySpec;
import java.security.spec.X509EncodedKeySpec;
import java.security.interfaces.RSAPrivateKey;
import java.security.interfaces.RSAPublicKey;
import java.util.Base64;
import java.util.HexFormat;
import java.util.UUID;

@Configuration
public class JwtKeyConfiguration {
    private static final Logger logger = LoggerFactory.getLogger(JwtKeyConfiguration.class);

    @Bean
    public KeyPair jwtKeyPair(
            @Value("${security.jwt.private-key-pem:}") String privateKeyPem,
            @Value("${security.jwt.public-key-pem:}") String publicKeyPem
    ) {
        if (privateKeyPem.isBlank() && publicKeyPem.isBlank()) {
            logger.warn("JWT key pair is ephemeral; configure JWT_PRIVATE_KEY_PEM and JWT_PUBLIC_KEY_PEM outside local development");
            return generateKeyPair();
        }
        if (privateKeyPem.isBlank() || publicKeyPem.isBlank()) {
            throw new IllegalStateException("Both JWT_PRIVATE_KEY_PEM and JWT_PUBLIC_KEY_PEM must be configured");
        }

        try {
            KeyFactory keyFactory = KeyFactory.getInstance("RSA");
            RSAPrivateKey privateKey = (RSAPrivateKey) keyFactory.generatePrivate(
                    new PKCS8EncodedKeySpec(decodePem(privateKeyPem))
            );
            RSAPublicKey publicKey = (RSAPublicKey) keyFactory.generatePublic(
                    new X509EncodedKeySpec(decodePem(publicKeyPem))
            );
            verifyKeyPair(privateKey, publicKey);
            return new KeyPair(publicKey, privateKey);
        } catch (Exception ex) {
            throw new IllegalStateException("JWT key pair is invalid", ex);
        }
    }

    @Bean
    public RSAKey rsaKey(KeyPair jwtKeyPair) {
        return new RSAKey.Builder((RSAPublicKey) jwtKeyPair.getPublic())
                .privateKey((RSAPrivateKey) jwtKeyPair.getPrivate())
                .keyID(keyId(jwtKeyPair))
                .build();
    }

    @Bean
    public JWKSource<SecurityContext> jwkSource(RSAKey rsaKey) {
        return new ImmutableJWKSet<>(new JWKSet(rsaKey));
    }

    @Bean
    public JwtEncoder jwtEncoder(JWKSource<SecurityContext> jwkSource) {
        return new NimbusJwtEncoder(jwkSource);
    }

    @Bean
    public JwtDecoder jwtDecoder(RSAKey rsaKey) throws Exception {
        return NimbusJwtDecoder.withPublicKey(rsaKey.toRSAPublicKey()).build();
    }

    private KeyPair generateKeyPair() {
        try {
            KeyPairGenerator generator = KeyPairGenerator.getInstance("RSA");
            generator.initialize(2048);
            return generator.generateKeyPair();
        } catch (Exception ex) {
            throw new IllegalStateException("Cannot generate JWT key pair", ex);
        }
    }

    private byte[] decodePem(String pem) {
        String encoded = pem
                .replaceAll("-----BEGIN [A-Z ]+-----", "")
                .replaceAll("-----END [A-Z ]+-----", "")
                .replaceAll("\\s", "");
        return Base64.getDecoder().decode(encoded);
    }

    private void verifyKeyPair(RSAPrivateKey privateKey, RSAPublicKey publicKey) throws Exception {
        byte[] challenge = UUID.randomUUID().toString().getBytes(java.nio.charset.StandardCharsets.UTF_8);
        Signature signature = Signature.getInstance("SHA256withRSA");
        signature.initSign(privateKey);
        signature.update(challenge);
        byte[] signedChallenge = signature.sign();
        signature.initVerify(publicKey);
        signature.update(challenge);
        if (!signature.verify(signedChallenge)) {
            throw new IllegalArgumentException("JWT public and private keys do not match");
        }
    }

    private String keyId(KeyPair keyPair) {
        try {
            byte[] digest = java.security.MessageDigest.getInstance("SHA-256")
                    .digest(keyPair.getPublic().getEncoded());
            return HexFormat.of().formatHex(digest, 0, 12);
        } catch (Exception ex) {
            throw new IllegalStateException("Cannot derive JWT key identifier", ex);
        }
    }
}
