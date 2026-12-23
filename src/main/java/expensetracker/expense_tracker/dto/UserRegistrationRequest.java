package expensetracker.expense_tracker.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * UserRegistrationRequest is a DTO (Data Transfer Object).
 *
 * A DTO carries data between the client (browser / Postman) and our application.
 * It is NOT a database entity, so it has no @Entity or @Id. Using a DTO means the
 * client can only send the fields we allow (name, email, password) and can never
 * set internal fields such as the user's id.
 *
 * The validation annotations below are checked automatically when a controller
 * method receives this object with @Valid. If any rule fails, the request is
 * rejected with the error message written in that annotation.
 *
 * IMPORTANT NOTE ABOUT PASSWORD LENGTH (BCrypt 72-byte limit):
 * BCrypt only uses the first 72 bytes of a password. That limit is counted in
 * UTF-8 BYTES, not in characters. For example, an emoji or a Tamil letter is a
 * single character but takes several bytes. Jakarta's @Size counts CHARACTERS,
 * so @Size alone can NOT enforce a 72-byte limit. That is why this class only
 * checks the minimum length (min = 8), and the 72-byte maximum is already
 * enforced inside UserService, where the password is turned into bytes.
 */
public class UserRegistrationRequest {

    // @NotBlank: rejects null, empty text "" and text with only spaces.
    // @Size(max = 100): matches the 100-character limit of the name column.
    @NotBlank(message = "Name is required")
    @Size(max = 100, message = "Name must not exceed 100 characters")
    private String name;

    // @Email: checks that the text looks like a valid email address.
    // @Size(max = 255): matches the 255-character limit of the email column.
    @NotBlank(message = "Email is required")
    @Email(message = "Email must be a valid email address")
    @Size(max = 255, message = "Email must not exceed 255 characters")
    private String email;

    // @Size(min = 8): a password must have at least 8 characters.
    // We deliberately do NOT trim or change the password anywhere in this class,
    // because spaces can be a real part of a password.
    // WRITE_ONLY: the password can be READ from incoming JSON, but it is never
    // written into any JSON response we send back.
    @NotBlank(message = "Password is required")
    @Size(min = 8, message = "Password must be at least 8 characters long")
    @JsonProperty(access = JsonProperty.Access.WRITE_ONLY)
    private String password;

    // Default (no-argument) constructor: needed so Jackson can create the
    // object from incoming JSON before filling in the fields.
    public UserRegistrationRequest() {
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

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

    // The password is intentionally left out of toString() so it can never
    // end up in logs or console output by accident.
    @Override
    public String toString() {
        return "UserRegistrationRequest{" +
                "name='" + name + '\'' +
                ", email='" + email + '\'' +
                '}';
    }
}
