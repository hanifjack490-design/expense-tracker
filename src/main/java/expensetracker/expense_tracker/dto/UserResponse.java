package expensetracker.expense_tracker.dto;

import expensetracker.expense_tracker.entity.User;

/**
 * Data Transfer Object (DTO) for sending user details back to the client.
 *
 * It contains only the fields that are safe to expose.
 * The password (and its hash) is deliberately left out.
 */
public class UserResponse {

    private Long id;
    private String name;
    private String email;

    // No-argument constructor: creates an empty object.
    // Libraries such as Jackson can use it when reading JSON.
    public UserResponse() {
    }

    // Parameterized constructor: creates an object with all values set.
    public UserResponse(Long id, String name, String email) {
        this.id = id;
        this.name = name;
        this.email = email;
    }

    /**
     * Converts a User entity into a UserResponse.
     *
     * It is static, so you can call it without creating an object first:
     * UserResponse response = UserResponse.fromEntity(user);
     *
     * @param user the entity to convert
     * @return a new UserResponse holding the id, name and email
     * @throws IllegalArgumentException if user is null
     */
    public static UserResponse fromEntity(User user) {
        // Fail early with a clear message instead of a NullPointerException.
        if (user == null) {
            throw new IllegalArgumentException("User must not be null");
        }

        // Copy only the safe fields. Never copy the password.
        return new UserResponse(
                user.getId(),
                user.getName(),
                user.getEmail()
        );
    }

    // Getters are needed so Jackson can include these fields in the JSON response.

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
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
}
