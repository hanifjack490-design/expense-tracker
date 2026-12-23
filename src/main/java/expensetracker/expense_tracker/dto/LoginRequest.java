package expensetracker.expense_tracker.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * DTO (Data Transfer Object): carries the login details sent by the client.
 *
 * It has no user id and no token. The client only proves who it is with
 * an email and a password.
 *
 * Security rules for this class:
 * - The password is kept exactly as received. It is never trimmed or
 *   changed, because even a space can be part of a password.
 * - There is deliberately no toString() method. The default one from Java
 *   prints only the class name and a hash code, never the field values,
 *   so the password cannot reach the logs. Do not add one that includes it.
 * - Never log objects of this class or its password.
 */
public class LoginRequest {

    // The validation annotations run when the controller parameter
    // is marked with @Valid.
    // @NotBlank rejects null, empty text and text with only spaces.
    // @Email checks that the text is formatted like an email address.
    // @Size(max = 255) matches the length of the email column.
    @NotBlank(message = "Email is required")
    @Email(message = "Email must be a valid email address")
    @Size(max = 255, message = "Email must not exceed 255 characters")
    private String email;

    // WRITE_ONLY: Jackson reads this value from the request JSON,
    // but never writes it into any JSON output.
    // Only @NotBlank is used. Password strength rules belong to registration,
    // and a login should simply check the password against the stored hash.
    @JsonProperty(access = JsonProperty.Access.WRITE_ONLY)
    @NotBlank(message = "Password is required")
    private String password;

    // No-argument constructor: creates an empty object, which Jackson
    // can then fill with values from the JSON request.
    public LoginRequest() {
    }

    // Parameterized constructor: handy for creating objects in tests.
    // "this.email" is the field, and "email" is the constructor parameter.
    public LoginRequest(String email, String password) {
        this.email = email;
        this.password = password;
    }

    // Getters return the values and setters change them.
    // The password is stored exactly as given, with no trimming.

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public String getPassword() {
        return password;
    }

    public void setPassword(String password) {
        this.password = password;
    }
}