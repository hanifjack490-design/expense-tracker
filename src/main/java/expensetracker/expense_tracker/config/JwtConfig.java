package expensetracker.expense_tracker.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.oauth2.core.OAuth2Error;
import org.springframework.security.oauth2.core.OAuth2TokenValidator;
import org.springframework.security.oauth2.core.OAuth2TokenValidatorResult;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtIssuerValidator;
import org.springframework.security.oauth2.jwt.JwtTimestampValidator;
import org.springframework.security.oauth2.jwt.JwtValidators;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.security.oauth2.jwt.NimbusJwtEncoder;

import javax.crypto.SecretKey;
import javax.crypto.spec.SecretKeySpec;
import java.util.Arrays;
import java.util.Base64;
import java.util.List;

/**
 * Configuration for creating and checking JWTs (JSON Web Tokens).
 *
 * A JWT is a signed text token. The server signs it when a user logs in,
 * and the client sends it back with later requests. The server checks the
 * signature to be sure the token was not changed.
 *
 * This app uses HS256 (HMAC with SHA-256). It is a "symmetric" method: the
 * same secret key both signs and checks tokens. So the key must stay private.
 *
 * Security rules followed in this class:
 * - The secret is never hardcoded, printed or logged. It comes from the
 *   JWT_SECRET environment variable through application.properties.
 * - Error messages never include the secret, a token or any claim value.
 */
// @Configuration marks this class as a source of beans. Spring runs the
// @Bean methods below once at startup and keeps the results, so other
// classes can receive them by injection.
@Configuration
public class JwtConfig {

    // HS256 needs a key of at least 256 bits, which is 32 bytes.
    private static final int MIN_SECRET_BYTES = 32;

    // The issuer ("iss" claim) says which application created the token.
    // It must match the issuer that JwtService puts into new tokens.
    private static final String ISSUER = "expense-tracker";

    /**
     * Creates the secret key used to sign and verify tokens.
     *
     * @Value reads a property when the bean is created.
     * "${jwt.secret}" refers to jwt.secret in application.properties,
     * which in turn reads the JWT_SECRET environment variable.
     * If that variable is missing, Spring stops the startup with an error
     * that names the property, not its value.
     *
     * The secret must be written as Base64 text. Base64 is a way to write
     * binary data using only letters, digits, + and /.
     * You can generate one with: openssl rand -base64 32
     */
    @Bean
    public SecretKey jwtSecretKey(@Value("${jwt.secret}") String base64Secret) {

        // Reject a missing or blank secret.
        if (base64Secret == null || base64Secret.isBlank()) {
            throw new IllegalStateException("jwt.secret must be set to a Base64-encoded value");
        }

        byte[] keyBytes;
        try {
            // trim() removes spaces or a trailing newline that
            // environment files often add by accident.
            keyBytes = Base64.getDecoder().decode(base64Secret.trim());
        } catch (IllegalArgumentException ex) {
            // The original exception is left out on purpose. Its message
            // can reveal a character from the secret.
            throw new IllegalStateException("jwt.secret is not valid Base64");
        }

        // Reject a secret that is too short to be safe.
        if (keyBytes.length < MIN_SECRET_BYTES) {
            Arrays.fill(keyBytes, (byte) 0);
            throw new IllegalStateException(
                    "jwt.secret must decode to at least " + MIN_SECRET_BYTES + " bytes (256 bits)");
        }

        // SecretKeySpec wraps the raw bytes as a Java SecretKey.
        // "HmacSHA256" names the algorithm the key will be used with.
        // The constructor makes its own copy of the bytes.
        SecretKey secretKey = new SecretKeySpec(keyBytes, "HmacSHA256");

        // Overwrite our temporary copy, so the secret does not
        // stay in memory longer than needed.
        Arrays.fill(keyBytes, (byte) 0);

        return secretKey;
    }

    /**
     * Creates the JwtEncoder, which builds and signs new tokens.
     * JwtService uses it to create the access token after login.
     * Spring injects the SecretKey bean from above.
     */
    @Bean
    public JwtEncoder jwtEncoder(SecretKey jwtSecretKey) {
        return NimbusJwtEncoder.withSecretKey(jwtSecretKey)
                .algorithm(MacAlgorithm.HS256)
                .build();
    }

    /**
     * Creates the JwtDecoder, which checks incoming tokens.
     *
     * When a token arrives, two things happen in this order:
     * 1. Signature check: Nimbus verifies the HS256 signature with the secret
     *    key. macAlgorithm(HS256) makes the decoder refuse tokens signed
     *    with any other algorithm. A token that fails here is never trusted.
     * 2. Claim validation: the validators below check the data in the token.
     *
     * Every validator must pass, or the token is rejected and the client
     * receives HTTP 401.
     */
    @Bean
    public JwtDecoder jwtDecoder(SecretKey jwtSecretKey) {

        NimbusJwtDecoder decoder = NimbusJwtDecoder.withSecretKey(jwtSecretKey)
                .macAlgorithm(MacAlgorithm.HS256)
                .build();

        // Timestamp validator: rejects expired tokens ("exp") and tokens that
        // are not valid yet ("nbf"), allowing a small clock difference of
        // 60 seconds by default.
        // Spring's default version accepts tokens that have no "exp" claim at
        // all. Setting allowEmptyExpiryClaim to false closes that gap, so a
        // token that never expires is rejected.
        JwtTimestampValidator timestampValidator = new JwtTimestampValidator();
        timestampValidator.setAllowEmptyExpiryClaim(false);

        // Issuer validator: the "iss" claim must be exactly "expense-tracker".
        // A missing or different issuer is rejected.
        JwtIssuerValidator issuerValidator = new JwtIssuerValidator(ISSUER);

        // Our own validators, added on top of Spring's defaults.
        List<OAuth2TokenValidator<Jwt>> extraValidators =
                List.of(timestampValidator, issuerValidator, subjectValidator());

        // createDefaultWithValidators keeps Spring's standard validators and
        // adds ours. Setting a validator with setJwtValidator() replaces
        // the decoder's default one, so the defaults must be included
        // here or they would be lost.
        decoder.setJwtValidator(JwtValidators.createDefaultWithValidators(extraValidators));

        return decoder;
    }

    /**
     * Creates a validator for the "sub" (subject) claim.
     * JwtService stores the user's database id there, so the subject must be
     * a positive whole number written as plain text, such as "42".
     *
     * OAuth2TokenValidator<Jwt> has a single method, so a lambda can
     * implement it. It returns success or failure for each token.
     */
    private OAuth2TokenValidator<Jwt> subjectValidator() {
        return jwt -> {
            String subject = jwt.getSubject();

            if (isPositiveUserId(subject)) {
                return OAuth2TokenValidatorResult.success();
            }

            // The error text is fixed and never includes the subject value
            // or any other part of the token.
            return OAuth2TokenValidatorResult.failure(new OAuth2Error(
                    "invalid_token",
                    "The token subject must be a positive user id",
                    null));
        };
    }

    // Returns true only for a canonical positive Long, such as "42".
    private boolean isPositiveUserId(String subject) {
        if (subject == null || subject.isBlank()) {
            return false;
        }
        try {
            long id = Long.parseLong(subject);

            // Also compare the text with the number written back as text.
            // This rejects forms such as "+42" or "042" that parseLong would accept.
            return id > 0 && subject.equals(Long.toString(id));
        } catch (NumberFormatException ex) {
            // Not a number at all, such as "abc" or "4.2".
            return false;
        }
    }
}