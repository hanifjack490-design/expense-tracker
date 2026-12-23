package expensetracker.expense_tracker.service;

import expensetracker.expense_tracker.dto.AddFundsRequest;
import expensetracker.expense_tracker.dto.WalletRequest;
import expensetracker.expense_tracker.dto.WalletResponse;
import expensetracker.expense_tracker.entity.User;
import expensetracker.expense_tracker.entity.Wallet;
import expensetracker.expense_tracker.entity.WalletTransaction;
import expensetracker.expense_tracker.repository.ExpenseRepository;
import expensetracker.expense_tracker.repository.UserRepository;
import expensetracker.expense_tracker.repository.WalletRepository;
import expensetracker.expense_tracker.repository.WalletTransactionRepository;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.annotation.Propagation;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.NoSuchElementException;

@Service
public class WalletService {

    private final WalletRepository walletRepository;
    private final WalletTransactionRepository transactionRepository;
    private final ExpenseRepository expenseRepository;
    private final UserRepository userRepository;

    // Constructor dependency injection.
    public WalletService(
            WalletRepository walletRepository,
            WalletTransactionRepository transactionRepository,
            ExpenseRepository expenseRepository,
            UserRepository userRepository) {

        this.walletRepository = walletRepository;
        this.transactionRepository = transactionRepository;
        this.expenseRepository = expenseRepository;
        this.userRepository = userRepository;
    }

    // ---------- CREATE WALLET ----------

    @Transactional
    public WalletResponse createWallet(
            Long userId,
            WalletRequest request) {

        validateUserId(userId);

        if (request == null) {
            throw new IllegalArgumentException(
                    "Wallet request is required");
        }

        User user = userRepository.findById(userId)
                .orElseThrow(() ->
                        new NoSuchElementException("User not found"));

        Wallet wallet = new Wallet(
                user,
                request.getName(),
                request.getOpeningBalance()
        );

        Wallet savedWallet = walletRepository.save(wallet);

        return WalletResponse.fromEntity(
                savedWallet,
                BigDecimal.ZERO,
                BigDecimal.ZERO
        );
    }

    // ---------- GET ALL WALLETS ----------

    @Transactional(readOnly = true)
    public List<WalletResponse> getAllWallets(Long userId) {

        validateUserId(userId);

        return walletRepository
                .findByUser_IdOrderByIdDesc(userId)
                .stream()
                .map(wallet -> buildResponse(wallet, userId))
                .toList();
    }

    // ---------- GET ACTIVE WALLETS ----------

    @Transactional(readOnly = true)
    public List<WalletResponse> getActiveWallets(Long userId) {

        validateUserId(userId);

        return walletRepository
                .findByUser_IdAndStatusOrderByIdDesc(
                        userId,
                        Wallet.Status.ACTIVE
                )
                .stream()
                .map(wallet -> buildResponse(wallet, userId))
                .toList();
    }

    // ---------- GET SINGLE WALLET ----------

    @Transactional(readOnly = true)
    public WalletResponse getWalletById(
            Long walletId,
            Long userId) {

        validateUserId(userId);
        validateWalletId(walletId);

        Wallet wallet = walletRepository
                .findByIdAndUser_Id(walletId, userId)
                .orElseThrow(() ->
                        new NoSuchElementException(
                                "Wallet not found"));

        return buildResponse(wallet, userId);
    }

    // ---------- ADD FUNDS ----------

    @Transactional
    public WalletResponse addFunds(
            Long walletId,
            Long userId,
            AddFundsRequest request) {

        if (request == null) {
            throw new IllegalArgumentException(
                    "Add funds request is required");
        }

        // Lock and verify wallet ownership.
        Wallet wallet = getLockedActiveWallet(walletId, userId);

        if (request.getTransactionDate() == null
                || request.getTransactionDate()
                .isAfter(LocalDate.now())) {

            throw new IllegalArgumentException(
                    "Invalid transaction date");
        }

        WalletTransaction transaction =
                new WalletTransaction(
                        wallet,
                        request.getAmount(),
                        request.getDescription(),
                        request.getTransactionDate()
                );

        // Save deposit before calculating the new balance.
        transactionRepository.saveAndFlush(transaction);

        return buildResponse(wallet, userId);
    }

    // ---------- CLOSE WALLET ----------

    @Transactional
    public WalletResponse closeWallet(
            Long walletId,
            Long userId) {

        Wallet wallet = getLockedActiveWallet(walletId, userId);

        wallet.closeWallet();

        // JPA automatically persists changes
        // when the transaction commits.
        return buildResponse(wallet, userId);
    }

    // ---------- WALLET SPENDING VALIDATION ----------

    // ExpenseService must call this method inside
    // the same transaction that saves the expense.
    @Transactional(propagation = Propagation.MANDATORY)
    public Wallet validateWalletForExpense(
            Long walletId,
            Long userId,
            BigDecimal amount) {

        if (amount == null || amount.signum() <= 0) {
            throw new IllegalArgumentException(
                    "Expense amount must be positive");
        }

        Wallet wallet = getLockedActiveWallet(walletId, userId);

        WalletResponse response = buildResponse(wallet, userId);

        if (amount.compareTo(response.remainingBalance()) > 0) {
            throw new IllegalArgumentException(
                    "Insufficient wallet balance");
        }

        return wallet;
    }

    // ---------- PRIVATE HELPERS ----------

    // Retrieve and lock a wallet owned by the user.
    private Wallet getLockedActiveWallet(
            Long walletId,
            Long userId) {

        validateUserId(userId);
        validateWalletId(walletId);

        Wallet wallet = walletRepository
                .findByIdAndUserIdForUpdate(walletId, userId)
                .orElseThrow(() ->
                        new NoSuchElementException(
                                "Wallet not found"));

        if (!wallet.isActive()) {
            throw new IllegalArgumentException(
                    "Wallet is closed");
        }

        return wallet;
    }

    // Calculate deposits, expenses and remaining balance.
    private WalletResponse buildResponse(
            Wallet wallet,
            Long userId) {

        BigDecimal totalDeposits =
                transactionRepository.getTotalDeposits(
                        wallet.getId(),
                        userId
                );

        BigDecimal totalExpenses =
                expenseRepository.getTotalExpensesByWalletId(
                        wallet.getId(),
                        userId
                );

        return WalletResponse.fromEntity(
                wallet,
                totalDeposits,
                totalExpenses
        );
    }

    // Validate the authenticated user's ID.
    private void validateUserId(Long userId) {

        if (userId == null || userId <= 0) {
            throw new IllegalArgumentException(
                    "Invalid user ID");
        }
    }

    // Validate wallet ID.
    private void validateWalletId(Long walletId) {

        if (walletId == null || walletId <= 0) {
            throw new IllegalArgumentException(
                    "Invalid wallet ID");
        }
    }
}
