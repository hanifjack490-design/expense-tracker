package expensetracker.expense_tracker.config;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.*;

import java.time.Instant;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
class JwtExpirationIntegrationTest {

    @Autowired
    private JwtEncoder jwtEncoder;

    @Autowired
    private JwtDecoder jwtDecoder;

    // Create a signed token for testing.
    private String createTestToken(
            Instant issuedAt, Instant expiresAt) {

        JwtClaimsSet claims = JwtClaimsSet.builder()
                .issuer("expense-tracker")
                .subject("5")
                .issuedAt(issuedAt)
                .expiresAt(expiresAt)
                .build();

        JwsHeader header = JwsHeader
                .with(MacAlgorithm.HS256)
                .build();

        return jwtEncoder.encode(
                JwtEncoderParameters.from(header, claims)
        ).getTokenValue();
    }

    // Test 1: A valid token must be accepted.
    @Test
    void validTokenShouldBeAccepted() {

        Instant now = Instant.now();

        String token = createTestToken(
                now,
                now.plusSeconds(900)
        );

        Jwt decodedToken = jwtDecoder.decode(token);

        assertEquals("5", decodedToken.getSubject());
        assertNotNull(decodedToken.getExpiresAt());
    }

    // Test 2: An expired token must be rejected.
    @Test
    void expiredTokenShouldBeRejected() {

        Instant now = Instant.now();

        String token = createTestToken(
                now.minusSeconds(1800),
                now.minusSeconds(900)
        );

        assertThrows(JwtValidationException.class, () ->
                jwtDecoder.decode(token)
        );
    }

    // Test 3: A token without expiry must be rejected.
    @Test
    void tokenWithoutExpiryShouldBeRejected() {

        JwtClaimsSet claims = JwtClaimsSet.builder()
                .issuer("expense-tracker")
                .subject("5")
                .issuedAt(Instant.now())
                .build();

        JwsHeader header = JwsHeader
                .with(MacAlgorithm.HS256)
                .build();

        String token = jwtEncoder.encode(
                JwtEncoderParameters.from(header, claims)
        ).getTokenValue();

        assertThrows(JwtValidationException.class, () ->
                jwtDecoder.decode(token)
        );
    }
}