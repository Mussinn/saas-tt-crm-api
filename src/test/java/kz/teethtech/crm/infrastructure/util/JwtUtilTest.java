package kz.teethtech.crm.infrastructure.util;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class JwtUtilTest {

    private static final String SECRET = "NzQ5dXpKVGkzU0tGVWtOd3FhbHpLZ0pDVjNDUXRBZUtXU3JqSWhBMQ==";

    private JwtUtil jwtUtil;

    @BeforeEach
    void setUp() {
        jwtUtil = new JwtUtil(SECRET, 60_000L);
    }

    @Test
    void generateAndExtractUsername() {
        String token = jwtUtil.generateToken("admin@test.com");
        assertThat(jwtUtil.extractUsername(token)).isEqualTo("admin@test.com");
        assertThat(jwtUtil.validateToken(token)).isTrue();
    }

    @Test
    void invalidateTamperedToken() {
        String token = jwtUtil.generateToken("admin@test.com");
        String tampered = token.substring(0, token.length() - 4) + "xxxx";
        assertThat(jwtUtil.validateToken(tampered)).isFalse();
    }

    @Test
    void invalidateExpiredToken() {
        JwtUtil shortLived = new JwtUtil(SECRET, 1L);
        String token = shortLived.generateToken("admin@test.com");
        try {
            Thread.sleep(5);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
        assertThat(shortLived.validateToken(token)).isFalse();
    }
}
