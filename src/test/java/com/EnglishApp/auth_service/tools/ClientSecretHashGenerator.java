package com.EnglishApp.auth_service.tools;

import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

import java.io.Console;

public final class ClientSecretHashGenerator {
    private ClientSecretHashGenerator() {
    }

    public static String encode(String clientSecret) {
        if (clientSecret == null || clientSecret.isBlank()) {
            throw new IllegalArgumentException("Client secret must not be blank");
        }
        return new BCryptPasswordEncoder().encode(clientSecret);
    }

    public static void main(String[] args) {
        Console console = System.console();
        String clientSecret;
        if (console != null) {
            char[] secret = console.readPassword("Client secret: ");
            if (secret == null) {
                throw new IllegalStateException("Failed to read client secret");
            }
            clientSecret = new String(secret);
        } else {
            clientSecret = System.getenv("LEARNING_SERVICE_OAUTH_CLIENT_SECRET");
            if (clientSecret == null || clientSecret.isBlank()) {
                throw new IllegalStateException(
                        "Run from a terminal or set LEARNING_SERVICE_OAUTH_CLIENT_SECRET in the test process environment"
                );
            }
        }

        System.out.println(encode(clientSecret));
    }
}
