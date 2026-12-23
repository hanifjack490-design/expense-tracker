package expensetracker.expense_tracker.controller;

import expensetracker.expense_tracker.dto.ExpenseResponse;
import java.time.LocalDate;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.PathVariable;
import expensetracker.expense_tracker.dto.ExpenseSummaryResponse;
import org.springframework.web.bind.annotation.DeleteMapping;
import expensetracker.expense_tracker.service.ExpenseService;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import expensetracker.expense_tracker.dto.ExpenseRequest;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.data.domain.Page;

import java.util.List;

/**
 * A controller receives HTTP requests and sends back HTTP responses.
 * Business logic and database access stay in the service layer.
 *
 * Every endpoint here is private. SecurityConfig requires a valid JWT,
 * and the user is identified only by that token, never by anything the
 * client sends in the URL, query or body.
 */
// @RestController marks this class as a web controller. Return values are
// written to the response body, usually as JSON.
@RestController
// @RequestMapping sets the base URL for every method in this class.
@RequestMapping("/api/expenses")
public class ExpenseController {

    // final: the service is set once and cannot be replaced.
    private final ExpenseService expenseService;

    // Constructor injection: Spring passes in the ExpenseService when it
    // creates this controller. With only one constructor,
    // the @Autowired annotation is not needed.
    public ExpenseController(ExpenseService expenseService) {
        this.expenseService = expenseService;
    }

    // @GetMapping handles HTTP GET requests to /api/expenses.
    //
    // @AuthenticationPrincipal gives the method the logged-in "principal".
    // With JWT authentication, that is the already verified token (a Jwt
    // object), so its claims can be trusted. Its signature, expiry, issuer
    // and subject were checked before this method was called.
    @GetMapping
    public ResponseEntity<List<ExpenseResponse>> getMyExpenses(
            @AuthenticationPrincipal Jwt jwt) {

        // The user id comes only from the token.
        Long userId = getAuthenticatedUserId(jwt);

        // The service loads the expenses and converts them to DTOs inside a
        // read-only transaction, so entities never reach the controller.
        List<ExpenseResponse> expenses = expenseService.getExpenseResponsesByUserId(userId);

        // 200 OK. If the user has no expenses, the body is an empty list: []
        return ResponseEntity.ok(expenses);
    }

    // Reads the user id from the token's subject ("sub" claim).
    // JwtConfig already rejects tokens with a bad subject, so this check
    // is an extra safety net.

    // Add this method inside the ExpenseController class:

    // @PostMapping handles HTTP POST requests to /api/expenses.
    // @RequestBody converts the JSON body into an ExpenseRequest.
    // @Valid checks its validation rules before this method runs.
    // If a rule fails, Spring responds with HTTP status 400.
    @PostMapping
    public ResponseEntity<ExpenseResponse> createExpense(
            @AuthenticationPrincipal Jwt jwt,
            @Valid @RequestBody ExpenseRequest request) {

        // The owner of the expense comes only from the verified token.
        // ExpenseRequest has no user id field, so the client cannot choose one.
        Long userId = getAuthenticatedUserId(jwt);

        // The service saves the expense and converts it to a DTO
        // inside one transaction.
        ExpenseResponse response = expenseService.createExpenseResponse(userId, request);

        // 201 Created means a new resource was successfully created.
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @PutMapping("/{id}")
    public ResponseEntity<ExpenseResponse> updateExpense(
        @PathVariable("id") Long expenseId,
        @AuthenticationPrincipal Jwt jwt,
        @Valid @RequestBody ExpenseRequest request) {

    // Get the logged-in user's ID from JWT.
    Long userId = getAuthenticatedUserId(jwt);

    // Update only an expense owned by this user.
    ExpenseResponse response =
            expenseService.updateExpenseResponse(
                    expenseId,
                    userId,
                    request
            );

    return ResponseEntity.ok(response);
}

@DeleteMapping("/{id}")
public ResponseEntity<Void> deleteExpense(
        @PathVariable("id") Long expenseId,
        @AuthenticationPrincipal Jwt jwt) {

    Long userId = getAuthenticatedUserId(jwt);

    expenseService.deleteExpense(expenseId, userId);

    return ResponseEntity.noContent().build();
}

    @GetMapping("/summary")
    public ResponseEntity<ExpenseSummaryResponse> getExpenseSummary(
        @AuthenticationPrincipal Jwt jwt) {

    // Get logged-in user's ID from JWT.
    Long userId = getAuthenticatedUserId(jwt);

    // Retrieve total amount and expense count.
    ExpenseSummaryResponse summary =
            expenseService.getExpenseSummary(userId);

    return ResponseEntity.ok(summary);
}
    @GetMapping("/category/{categoryId}")
public ResponseEntity<List<ExpenseResponse>> getExpensesByCategory(
        @PathVariable("categoryId") Long categoryId,
        @AuthenticationPrincipal Jwt jwt) {

    Long userId = getAuthenticatedUserId(jwt);

    List<ExpenseResponse> expenses =
            expenseService.getExpenseResponsesByCategory(
                    userId, categoryId);

    return ResponseEntity.ok(expenses);
}
    @GetMapping("/date-range")
public ResponseEntity<List<ExpenseResponse>> getExpensesByDateRange(
        @AuthenticationPrincipal Jwt jwt,

        @RequestParam("startDate")
        @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
        LocalDate startDate,

        @RequestParam("endDate")
        @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
        LocalDate endDate) {

    Long userId = getAuthenticatedUserId(jwt);

    List<ExpenseResponse> expenses =
            expenseService.getExpenseResponsesByDateRange(
                    userId, startDate, endDate);

    return ResponseEntity.ok(expenses);
}

@GetMapping(params = "page")
public ResponseEntity<Page<ExpenseResponse>> getPaginatedExpenses(
        @AuthenticationPrincipal Jwt jwt,
        @RequestParam("page") int page,
        @RequestParam(name = "size", defaultValue = "10") int size) {

    Long userId = getAuthenticatedUserId(jwt);

    Page<ExpenseResponse> expenses =
            expenseService.getPaginatedExpenses(
                    userId, page, size);

    return ResponseEntity.ok(expenses);
}

    private Long getAuthenticatedUserId(Jwt jwt) {
        if (jwt == null || jwt.getSubject() == null) {
            throw new BadCredentialsException("Invalid authentication token");
        }
        try {
            long userId = Long.parseLong(jwt.getSubject());
            if (userId <= 0) {
                throw new BadCredentialsException("Invalid authentication token");
            }
            return userId;
        } catch (NumberFormatException ex) {
            // The subject value is not included in the message or logs.
            throw new BadCredentialsException("Invalid authentication token");
        }
    }
}
