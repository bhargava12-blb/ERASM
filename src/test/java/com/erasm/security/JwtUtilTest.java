package com.erasm.security;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import io.jsonwebtoken.ExpiredJwtException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.test.util.ReflectionTestUtils;

/**
 * JwtUtil has no Spring context dependency beyond its @Value-injected
 * config, so this is a plain unit test - the three fields are set directly
 * via reflection to mirror what @Value would inject from application.properties.
 */
class JwtUtilTest {

    private static final String TEST_SECRET = "TestOnlyErasmSecretKeyForJUnitTestExecutionMustBeLongEnough";

    private JwtUtil jwtUtil;
    private UserDetails userDetails;

    @BeforeEach
    void setUp() {
        jwtUtil = new JwtUtil();
        ReflectionTestUtils.setField(jwtUtil, "secret", TEST_SECRET);
        ReflectionTestUtils.setField(jwtUtil, "expirationMs", 3_600_000L);        // 1 hour
        ReflectionTestUtils.setField(jwtUtil, "refreshExpirationMs", 7_200_000L); // 2 hours

        userDetails = User.withUsername("kavya.nair@example.com")
                .password("irrelevant-for-this-test")
                .authorities("ROLE_EMPLOYEE")
                .build();
    }

    @Test
    void generateToken_containsCorrectUsername() {
        String token = jwtUtil.generateToken(userDetails);

        assertThat(jwtUtil.extractUsername(token)).isEqualTo("kavya.nair@example.com");
    }

    @Test
    void generateToken_isValidForTheSameUser() {
        String token = jwtUtil.generateToken(userDetails);

        assertThat(jwtUtil.isTokenValid(token, userDetails)).isTrue();
    }

    @Test
    void generateToken_isNotValidForADifferentUser() {
        String token = jwtUtil.generateToken(userDetails);
        UserDetails someoneElse = User.withUsername("someone.else@example.com")
                .password("irrelevant")
                .authorities("ROLE_EMPLOYEE")
                .build();

        assertThat(jwtUtil.isTokenValid(token, someoneElse)).isFalse();
    }

    @Test
    void generateToken_isNotFlaggedAsARefreshToken() {
        String token = jwtUtil.generateToken(userDetails);

        assertThat(jwtUtil.isRefreshToken(token)).isFalse();
    }

    @Test
    void generateRefreshToken_isFlaggedAsARefreshToken() {
        String refreshToken = jwtUtil.generateRefreshToken(userDetails);

        assertThat(jwtUtil.isRefreshToken(refreshToken)).isTrue();
    }

    @Test
    void generateRefreshToken_passesIsRefreshTokenValid() {
        String refreshToken = jwtUtil.generateRefreshToken(userDetails);

        assertThat(jwtUtil.isRefreshTokenValid(refreshToken, userDetails)).isTrue();
    }

    @Test
    void generateToken_failsIsRefreshTokenValid_evenThoughItIsOtherwiseValid() {
        // Guards the exact regression this endpoint was built to prevent: a normal
        // short-lived access token must never be usable against /auth/refresh-token.
        String accessToken = jwtUtil.generateToken(userDetails);

        assertThat(jwtUtil.isTokenValid(accessToken, userDetails)).isTrue();
        assertThat(jwtUtil.isRefreshTokenValid(accessToken, userDetails)).isFalse();
    }

    @Test
    void expiredToken_throwsExpiredJwtExceptionOnParse() {
        // JJWT validates the "exp" claim during parsing itself, so an already-expired
        // token throws ExpiredJwtException the moment any claim is read from it - it
        // never reaches JwtUtil's own isTokenExpired() check. Callers (JwtAuthenticationFilter,
        // AuthServiceImpl.refreshToken) are written to catch this broadly, but this test
        // documents the real failure mode so nobody "fixes" it into a silent false later.
        ReflectionTestUtils.setField(jwtUtil, "expirationMs", -1_000L); // already expired
        String expiredToken = jwtUtil.generateToken(userDetails);

        assertThatThrownBy(() -> jwtUtil.extractUsername(expiredToken))
                .isInstanceOf(ExpiredJwtException.class);
        assertThatThrownBy(() -> jwtUtil.isTokenValid(expiredToken, userDetails))
                .isInstanceOf(ExpiredJwtException.class);
    }

    @Test
    void extractExpiration_isAfterIssueTimeByTheConfiguredDuration() {
        String token = jwtUtil.generateToken(userDetails);
        long now = System.currentTimeMillis();

        long expiryMillis = jwtUtil.extractExpiration(token).getTime();

        // allow a small tolerance for test execution time
        assertThat(expiryMillis).isCloseTo(now + 3_600_000L, org.assertj.core.data.Offset.offset(5_000L));
    }
}
