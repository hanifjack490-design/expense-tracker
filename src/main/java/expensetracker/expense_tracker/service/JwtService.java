package expensetracker.expense_tracker.service;

import expensetracker.expense_tracker.entity.User;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.stereotype.Service;

import java.time.Instant;

/**
 * Creates signed JWT access tokens for users.
 *
 * A JWT is made of three parts: a header (how it is signed), claims (the
 * data inside it) and a signature. Claims are only encoded, not encrypted,
 * so anyone holding the token can read them. That is why only the minimum
 * is stored in them.
 *
 * Security rules followed in this class:
 * - The token holds only the user's id, the issuer and the timestamps.
 *   No password, password hash, email or other personal data is included.
 * - Tokens and secret keys are never printed or logged.
 */
// @Service marks this class as a service component, so Spring creates
// it once and can inject it into other classes.
@Service
public class JwtService {

    // The issuer ("iss" claim) says which application created the token.
    private static final String ISSUER = "expense-tracker";

    // final: the values are set once in the constructor and never replaced.
    private final JwtEncoder jwtEncoder;
    private final long expirationSeconds;

    /**
     * Constructor injection: Spring passes in the JwtEncoder bean from
     * JwtConfig. With only one constructor, @Autowired is not needed.
     *
     * @Value reads jwt.expiration-seconds from application.properties.
     * It is the token lifetime in seconds (900 seconds = 15 minutes).
     */
    public JwtService(JwtEncoder jwtEncoder,
                      @Value("${jwt.expiration-seconds}") long expirationSeconds) {

        // Fail at startup if the setting is wrong, instead of creating
        // tokens that are already expired.
        if (expirationSeconds <= 0) {
            throw new IllegalStateException("jwt.expiration-seconds must be a positive number");
        }

        this.jwtEncoder = jwtEncoder;
        this.expirationSeconds = expirationSeconds;
    }

    /**
     * Creates a signed access token for the given user.
     *
     * @param user the user the token is for. It must be saved already,
     *             so it has a database id.
     * @return the encoded token string
     * @throws IllegalArgumentException if the user or its id is missing or invalid
     */
    public String generateToken(User user) {

        // Reject bad input before doing any work.
        if (user == null) {
            throw new IllegalArgumentException("User must not be null");
        }
        if (user.getId() == null || user.getId() <= 0) {
            throw new IllegalArgumentException("User must have a valid id");
        }

        // Instant is a point in time. The token is valid from "now"
        // until "now + expirationSeconds".
        Instant issuedAt = Instant.now();
        Instant expiresAt = issuedAt.plusSeconds(expirationSeconds);

        // Claims are the data stored inside the token.
        // subject ("sub"): who the token is about. Here it is the user's id as text.
        // issuedAt ("iat") and expiresAt ("exp"): the token's lifetime.
        // The decoder automatically rejects the token after it expires.
        JwtClaimsSet claims = JwtClaimsSet.builder()
                .issuer(ISSUER)
                .subject(String.valueOf(user.getId()))
                .issuedAt(issuedAt)
                .expiresAt(expiresAt)
                .build();

        // The header describes how the token is signed.
        // It is set explicitly to HS256 to match the key and decoder in JwtConfig.
        JwsHeader header = JwsHeader.with(MacAlgorithm.HS256).build();

        // encode() signs the claims with the secret key and returns the token.
        // getTokenValue() gives the final token text, such as xxxxx.yyyyy.zzzzz
        return jwtEncoder
                .encode(JwtEncoderParameters.from(header, claims))
                .getTokenValue();
    }

    /**
     * Returns the token lifetime in seconds.
     * Useful for telling the client how long a token stays valid,
     * for example in LoginResponse.expiresIn.
     */
    public long getExpirationSeconds() {
        return expirationSeconds;
    }
}