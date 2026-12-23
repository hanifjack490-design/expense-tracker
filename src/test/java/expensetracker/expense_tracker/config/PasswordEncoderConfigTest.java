package expensetracker.expense_tracker.config;

import org.junit.jupiter.api.Test;
import org.springframework.security.crypto.password.PasswordEncoder;

import static org.junit.jupiter.api.Assertions.*;

class PasswordEncoderConfigTest {

    @Test
    void testPasswordHashing() {

        PasswordEncoder encoder =
                new PasswordEncoderConfig().passwordEncoder();

        String password = "Demo@123";

        String hash1 = encoder.encode(password);
        String hash2 = encoder.encode(password);

        System.out.println("Hash 1: " + hash1);
        System.out.println("Hash 2: " + hash2);

        System.out.println("Correct password: "
                + encoder.matches(password, hash1));

        System.out.println("Wrong password: "
                + encoder.matches("Wrong123", hash1));

        assertTrue(encoder.matches(password, hash1));
        assertFalse(encoder.matches("Wrong123", hash1));
        assertNotEquals(hash1, hash2);
    }
}