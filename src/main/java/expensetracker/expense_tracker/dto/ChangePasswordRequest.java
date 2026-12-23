package expensetracker.expense_tracker.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * Data Transfer Object (DTO) for a change-password request.
 *
 * It has no user id. The id is passed separately to
 * UserService.changePassword(id, oldPassword, newPassword).
 *
 * Security rules for this class:
 * - Passwords are stored exactly as received. Never trim or change them,
 *   because even a space can be part of a password.
 * - Do not add a toString() that includes them, and never log them.
 *
 * About BCrypt: it has a limit of 72 bytes in UTF-8. This is not the same
 * as 72 characters, since some characters take 2 to 4 bytes.
 * That limit is enforced in UserService, not in this class.
 */
public class ChangePasswordRequest {

    // WRITE_ONLY: Jackson reads this value from the request JSON,
    // but never writes it into any JSON output.
    // There is no minimum length here, so that any existing password
    // can still be checked against the stored hash.
    @JsonProperty(access = JsonProperty.Access.WRITE_ONLY)
    @NotBlank(message = "Old password is required")
    private String oldPassword;

    // @Size(min = 8) requires the new password to be at least 8 characters.
    @JsonProperty(access = JsonProperty.Access.WRITE_ONLY)
    @NotBlank(message = "New password is required")
    @Size(min = 8, message = "New password must be at least 8 characters long")
    private String newPassword;

    // No-argument constructor: used by Jackson to create the object.
    public ChangePasswordRequest() {
    }

    // Parameterized constructor: handy for tests.
    public ChangePasswordRequest(String oldPassword, String newPassword) {
        this.oldPassword = oldPassword;
        this.newPassword = newPassword;
    }

    // Getters are needed so the controller can pass the values to the service.

    public String getOldPassword() {
        return oldPassword;
    }

    public void setOldPassword(String oldPassword) {
        this.oldPassword = oldPassword;
    }

    public String getNewPassword() {
        return newPassword;
    }

    public void setNewPassword(String newPassword) {
        this.newPassword = newPassword;
    }
}
