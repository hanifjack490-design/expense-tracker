package expensetracker.expense_tracker.dto;
 
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
 
/**
 * Data Transfer Object (DTO) for the data a client sends to update a user.
 *
 * It has no id, because the id of the user to update is passed separately
 * to UserService.updateUser(id, name, email).
 * It has no password, because changing a password should be its own operation.
 */
public class UserUpdateRequest {
 
    // @NotBlank rejects null, "" and text made only of spaces.
    // @Size keeps the value within the database column length.
    @NotBlank(message = "Name is required")
    @Size(max = 100, message = "Name must not exceed 100 characters")
    private String name;
 
    // @Email checks that the text is formatted like an email address.
    // It does not check that the mailbox really exists.
    @NotBlank(message = "Email is required")
    @Email(message = "Email must be a valid email address")
    @Size(max = 255, message = "Email must not exceed 255 characters")
    private String email;
 
    // No-argument constructor: Jackson can use it to create the object
    // before filling in the values from the JSON request.
    public UserUpdateRequest() {
    }
 
    // Parameterized constructor: handy for creating objects in tests.
    public UserUpdateRequest(String name, String email) {
        this.name = name;
        this.email = email;
    }
 
    // Getters and setters
 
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
}
 

