package expensetracker.expense_tracker.dto;

/**
 * DTO (Data Transfer Object): carries the result of a successful login
 * back to the client.
 *
 * Security rules for this class:
 * - It holds an access token, which acts like a temporary password.
 *   Anyone who has it can act as the user until it expires.
 * - There is deliberately no toString() method. The default one from Java
 *   prints only the class name and a hash code, never the field values,
 *   so the token cannot reach the logs. Do not add one that includes it.
 * - Never log objects of this class or the token itself.
 * - It contains UserResponse, which has no password or password hash.
 */
public class LoginResponse {

    // The token string the client sends with later requests.
    private String accessToken;

    // The kind of token. "Bearer" means the client sends it in the header:
    // Authorization: Bearer <token>
    // The value "Bearer" is the default, so most code does not set it.
    private String tokenType = "Bearer";

    // How long the token stays valid, counted in seconds.
    // long (lowercase) is a primitive type, so it can never be null.
    private long expiresIn;

    // Safe details about the logged-in user (id, name, email).
    private UserResponse user;

    // No-argument constructor: creates an empty object.
    // tokenType still gets its default value of "Bearer".
    public LoginResponse() {
    }

    // Parameterized constructor: creates an object with the main values set.
    // tokenType is not a parameter, so it keeps its default of "Bearer".
    // "this.accessToken" is the field, and "accessToken" is the parameter.
    public LoginResponse(String accessToken, long expiresIn, UserResponse user) {
        this.accessToken = accessToken;
        this.expiresIn = expiresIn;
        this.user = user;
    }

    // Getters return the values. Jackson uses them to build the JSON response.
    // Setters change the values.

    public String getAccessToken() {
        return accessToken;
    }

    public void setAccessToken(String accessToken) {
        this.accessToken = accessToken;
    }

    public String getTokenType() {
        return tokenType;
    }

    public void setTokenType(String tokenType) {
        this.tokenType = tokenType;
    }

    public long getExpiresIn() {
        return expiresIn;
    }

    public void setExpiresIn(long expiresIn) {
        this.expiresIn = expiresIn;
    }

    public UserResponse getUser() {
        return user;
    }

    public void setUser(UserResponse user) {
        this.user = user;
    }
}
