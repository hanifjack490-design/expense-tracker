package expensetracker.expense_tracker.controller;

import expensetracker.expense_tracker.dto.LoginRequest;
import expensetracker.expense_tracker.dto.LoginResponse;
import expensetracker.expense_tracker.dto.UserRegistrationRequest;
import expensetracker.expense_tracker.dto.UserResponse;
import expensetracker.expense_tracker.entity.User;
import expensetracker.expense_tracker.service.AuthenticationService;
import expensetracker.expense_tracker.service.UserService;
import jakarta.validation.Valid;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * A controller receives HTTP requests and sends back HTTP responses.
 * Business logic stays in the service layer: password hashing and
 * registration in UserService, login checks in AuthenticationService.
 */
// @RestController marks this class as a web controller. Return values are
// written to the response body, usually as JSON.
@RestController
// @RequestMapping sets the base URL for every method in this class.
@RequestMapping("/api/users")
public class UserController {

    // final: the services are set once and cannot be replaced.
    private final UserService userService;
    private final AuthenticationService authenticationService;

    // Constructor injection: Spring passes in both services when it
    // creates this controller. With only one constructor,
    // the @Autowired annotation is not needed.
    public UserController(UserService userService,
                          AuthenticationService authenticationService) {
        this.userService = userService;
        this.authenticationService = authenticationService;
    }

    // @PostMapping handles HTTP POST requests to /api/users/register.
    // @RequestBody converts the JSON request body into a Java object.
    // @Valid checks the validation rules before this method runs.
    // If a rule fails, Spring responds with HTTP status 400.
    @PostMapping("/register")
    public ResponseEntity<UserResponse> registerUser(
            @Valid @RequestBody UserRegistrationRequest request) {

        // Pass the values to the service, which hashes the password.
        // Never log the request or the password.
        // Exceptions from the service are not caught here. The global
        // exception handler turns them into proper responses.
        User user = userService.registerUser(
                request.getName(),
                request.getEmail(),
                request.getPassword()
        );

        // UserResponse has no password field, so the hash is never sent.
        UserResponse response = UserResponse.fromEntity(user);

        // 201 Created means a new resource was successfully created.
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    // Handles HTTP POST requests to /api/users/login.
    // The request body holds the email and password, and @Valid checks
    // that both are present before this method runs.
    @PostMapping("/login")
    public ResponseEntity<LoginResponse> login(
            @Valid @RequestBody LoginRequest request) {

        // The service checks the credentials and creates the token.
        // Never log the request, the password or the token.
        // BadCredentialsException is not caught here, because
        // GlobalExceptionHandler already handles it.
        LoginResponse response = authenticationService.login(request);

        // 200 OK means the login succeeded.
        // Cache-Control: no-store tells browsers and proxies never to keep
        // a copy of this response, because it contains an access token.
        return ResponseEntity.ok()
                .cacheControl(CacheControl.noStore())
                .body(response);
    }
}