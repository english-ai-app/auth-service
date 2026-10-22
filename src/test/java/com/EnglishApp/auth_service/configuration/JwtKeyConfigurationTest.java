package com.EnglishApp.auth_service.configuration;

import org.junit.jupiter.api.Test;

import java.security.KeyPair;
import java.security.KeyPairGenerator;
import java.util.Base64;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class JwtKeyConfigurationTest {
    private final JwtKeyConfiguration configuration = new JwtKeyConfiguration();

    @Test
    void loadsMatchingPemKeysAndKeepsKeyIdStable() throws Exception {
        KeyPairGenerator generator = KeyPairGenerator.getInstance("RSA");
        generator.initialize(2048);
        KeyPair source = generator.generateKeyPair();

        String privateKey = pem("PRIVATE KEY", source.getPrivate().getEncoded());
        String publicKey = pem("PUBLIC KEY", source.getPublic().getEncoded());
        KeyPair loaded = configuration.jwtKeyPair(privateKey, publicKey);
        KeyPair loadedAgain = configuration.jwtKeyPair(privateKey, publicKey);

        assertEquals(
                configuration.rsaKey(loaded).getKeyID(),
                configuration.rsaKey(loadedAgain).getKeyID()
        );
    }

    @Test
    void rejectsMismatchedPemKeys() throws Exception {
        KeyPairGenerator generator = KeyPairGenerator.getInstance("RSA");
        generator.initialize(2048);
        KeyPair privateKeyPair = generator.generateKeyPair();
        KeyPair publicKeyPair = generator.generateKeyPair();

        assertThrows(
                IllegalStateException.class,
                () -> configuration.jwtKeyPair(
                        pem("PRIVATE KEY", privateKeyPair.getPrivate().getEncoded()),
                        pem("PUBLIC KEY", publicKeyPair.getPublic().getEncoded())
                )
        );
    }

    private String pem(String type, byte[] encoded) {
        String body = Base64.getMimeEncoder(64, new byte[] {'\n'}).encodeToString(encoded);
        return "-----BEGIN " + type + "-----\n" + body + "\n-----END " + type + "-----";
    }
}
