package expensetracker.expense_tracker.controller;

import expensetracker.expense_tracker.dto.AddFundsRequest;
import expensetracker.expense_tracker.dto.WalletRequest;
import expensetracker.expense_tracker.dto.WalletResponse;
import expensetracker.expense_tracker.service.WalletService;

import jakarta.validation.Valid;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/wallets")
public class WalletController {

    private final WalletService walletService;

    // Constructor dependency injection.
    public WalletController(WalletService walletService) {
        this.walletService = walletService;
    }

    // Create a new wallet.
    @PostMapping
    public ResponseEntity<WalletResponse> createWallet(
            @AuthenticationPrincipal Jwt jwt,
            @Valid @RequestBody WalletRequest request) {

        Long userId = getAuthenticatedUserId(jwt);

        WalletResponse response =
                walletService.createWallet(userId, request);

        return ResponseEntity.status(HttpStatus.CREATED)
                .body(response);
    }

    // Retrieve all wallets belonging to the user.
    @GetMapping
    public ResponseEntity<List<WalletResponse>> getAllWallets(
            @AuthenticationPrincipal Jwt jwt) {

        Long userId = getAuthenticatedUserId(jwt);

        return ResponseEntity.ok(
                walletService.getAllWallets(userId));
    }

    // Retrieve active wallets only.
    @GetMapping("/active")
    public ResponseEntity<List<WalletResponse>> getActiveWallets(
            @AuthenticationPrincipal Jwt jwt) {

        Long userId = getAuthenticatedUserId(jwt);

        return ResponseEntity.ok(
                walletService.getActiveWallets(userId));
    }

    // Retrieve one wallet and its balance.
    @GetMapping("/{id}")
    public ResponseEntity<WalletResponse> getWalletById(
            @PathVariable("id") Long walletId,
            @AuthenticationPrincipal Jwt jwt) {

        Long userId = getAuthenticatedUserId(jwt);

        return ResponseEntity.ok(
                walletService.getWalletById(walletId, userId));
    }

    // Add additional money to a wallet.
    @PostMapping("/{id}/funds")
    public ResponseEntity<WalletResponse> addFunds(
            @PathVariable("id") Long walletId,
            @AuthenticationPrincipal Jwt jwt,
            @Valid @RequestBody AddFundsRequest request) {

        Long userId = getAuthenticatedUserId(jwt);

        return ResponseEntity.status(HttpStatus.CREATED)
                .body(walletService.addFunds(
                        walletId, userId, request));
    }

    // Close an existing wallet.
    @PatchMapping("/{id}/close")
    public ResponseEntity<WalletResponse> closeWallet(
            @PathVariable("id") Long walletId,
            @AuthenticationPrincipal Jwt jwt) {

        Long userId = getAuthenticatedUserId(jwt);

        return ResponseEntity.ok(
                walletService.closeWallet(walletId, userId));
    }

    // Extract user ID from the verified JWT.
    private Long getAuthenticatedUserId(Jwt jwt) {

        if (jwt == null || jwt.getSubject() == null) {
            throw new BadCredentialsException(
                    "Invalid authentication token");
        }

        try {
            long userId = Long.parseLong(jwt.getSubject());

            if (userId <= 0) {
                throw new BadCredentialsException(
                        "Invalid authentication token");
            }

            return userId;

        } catch (NumberFormatException ex) {
            throw new BadCredentialsException(
                    "Invalid authentication token");
        }
    }
}
