package com.example.bankcards.security;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

import java.time.Duration;

@Data
@Component
@ConfigurationProperties(prefix = "jwt")
public class JwtProperties {
    private String secret;
    private Duration expiration = Duration.ofHours(24);

    public long getExpirationInMillis() {
        return expiration.toMillis();
    }
}
