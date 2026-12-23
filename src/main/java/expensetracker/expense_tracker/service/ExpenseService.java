package expensetracker.expense_tracker.service;

import expensetracker.expense_tracker.entity.Category;
import expensetracker.expense_tracker.entity.Wallet;
import expensetracker.expense_tracker.repository.WalletRepository;
import org.springframework.transaction.annotation.Isolation;
import expensetracker.expense_tracker.dto.ExpenseSummaryResponse;
import expensetracker.expense_tracker.dto.ExpenseRequest;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import expensetracker.expense_tracker.dto.ExpenseResponse;
import expensetracker.expense_tracker.entity.Expense;
import expensetracker.expense_tracker.entity.User;
import expensetracker.expense_tracker.repository.CategoryRepository;
import expensetracker.expense_tracker.repository.ExpenseRepository;
import expensetracker.expense_tracker.repository.UserRepository;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.List;
import java.util.NoSuchElementException;

@Service
public class ExpenseService {

    private static final int MAX_DESCRIPTION_LENGTH = 255;

    private static final BigDecimal MAX_AMOUNT =
            new BigDecimal("99999999.99");

    private final ExpenseRepository expenseRepository;
    private final UserRepository userRepository;
    private final CategoryRepository categoryRepository;

    private final WalletRepository walletRepository;
    private final WalletService walletService;

    // Constructor Dependency Injection
    public ExpenseService(ExpenseRepository expenseRepository,
                          UserRepository userRepository,
                          CategoryRepository categoryRepository,
                          WalletRepository walletRepository,
                          WalletService walletService) {

        this.expenseRepository = expenseRepository;
        this.userRepository = userRepository;
        this.categoryRepository = categoryRepository;
        this.walletRepository = walletRepository;
        this.walletService = walletService;
    }

    // Keep the original personal-expense method for existing callers.
    @Transactional(isolation = Isolation.READ_COMMITTED)
    public Expense createExpense(Long userId, Long categoryId, BigDecimal amount,
                                 String description, LocalDate expenseDate) {
        return create(userId, categoryId, amount, description, expenseDate, null);
    }

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public ExpenseResponse createExpenseResponse(Long userId, ExpenseRequest request) {
        requireRequest(request);
        Expense expense = create(userId, request.getCategoryId(), request.getAmount(),
                request.getDescription(), request.getExpenseDate(), request.getWalletId());
        return ExpenseResponse.fromEntity(expense);
    }

    private Expense create(Long userId, Long categoryId, BigDecimal amount,
                           String description, LocalDate date, Long walletId) {
        User user = findUser(userId);
        Category category = findCategory(categoryId);
        BigDecimal cost = validateAmount(amount);
        Expense expense = new Expense();
        expense.setUser(user);
        expense.setCategory(category);
        expense.setAmount(cost);
        expense.setDescription(validateDescription(description));
        expense.setExpenseDate(validateDate(date));

        if (walletId != null) {
            // This locks the owner's active wallet until the expense commits.
            expense.setWallet(walletService.validateWalletForExpense(walletId, userId, cost));
        }
        return expenseRepository.save(expense);
    }

    // ---------- READ ----------

    @Transactional(readOnly = true)
    public List<Expense> getAllExpensesByUser(Long userId) {

        findUser(userId);

        return expenseRepository.findByUser_Id(userId);
    }

    // Convert inside the transaction so lazy relationships remain available.
    @Transactional(readOnly = true)
    public List<ExpenseResponse> getExpenseResponsesByUserId(Long userId) {

        if (userId == null || userId <= 0) {
            throw new IllegalArgumentException(
                    "User id must be a positive number");
        }

        return expenseRepository.findByUser_Id(userId)
                .stream()
                .map(ExpenseResponse::fromEntity)
                .toList();
    }

    @Transactional(readOnly = true)
    public Expense getExpenseById(Long expenseId, Long userId) {

        return findOwnedExpense(expenseId, userId);
    }

    @Transactional(readOnly = true)
    public List<Expense> getExpensesByCategory(
            Long userId, Long categoryId) {

        findUser(userId);
        findCategory(categoryId);

        return expenseRepository
                .findByUser_IdAndCategory_Id(userId, categoryId);
    }

    @Transactional(readOnly = true)
    public List<Expense> getExpensesByDateRange(
            Long userId, LocalDate startDate, LocalDate endDate) {

        findUser(userId);

        if (startDate == null || endDate == null) {
            throw new IllegalArgumentException(
                    "Start date and end date are required");
        }

        if (startDate.isAfter(endDate)) {
            throw new IllegalArgumentException(
                    "Start date must not be after end date");
        }

        return expenseRepository
                .findByUser_IdAndExpenseDateBetween(
                        userId, startDate, endDate);
    }

    @Transactional(readOnly = true)
    public List<ExpenseResponse> getExpenseResponsesByDateRange(
            Long userId, LocalDate startDate, LocalDate endDate) {

        return getExpensesByDateRange(userId, startDate, endDate)
                .stream()
                .map(ExpenseResponse::fromEntity)
                .toList();
    }

    @Transactional(readOnly = true)
    public Page<ExpenseResponse> getPaginatedExpenses(
            Long userId, int page, int size) {

        requireId(userId, "User id");

        if (page < 0) {
            throw new IllegalArgumentException(
                    "Page number cannot be negative");
        }

        if (size < 1 || size > 100) {
            throw new IllegalArgumentException(
                    "Page size must be between 1 and 100");
        }

        PageRequest pageRequest = PageRequest.of(
                page,
                size,
                Sort.by(
                        Sort.Order.desc("expenseDate"),
                        Sort.Order.desc("id")
                )
        );

        return expenseRepository
                .findByUser_Id(userId, pageRequest)
                .map(ExpenseResponse::fromEntity);
    }



    @Transactional(readOnly = true)
    public List<ExpenseResponse> getExpenseResponsesByCategory(
            Long userId, Long categoryId) {

        // Retrieve expenses belonging to the logged-in user.
        return getExpensesByCategory(userId, categoryId)
                .stream()
                .map(ExpenseResponse::fromEntity)
                .toList();
    }


    // ---------- UPDATE ----------

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public Expense updateExpense(Long expenseId, Long userId, Long categoryId,
                                 BigDecimal amount, String description, LocalDate expenseDate) {
        // Legacy callers never change the existing wallet assignment.
        return update(expenseId, userId, categoryId, amount, description,
                expenseDate, false, null);
    }

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public ExpenseResponse updateExpenseResponse(Long expenseId, Long userId,
                                                  ExpenseRequest request) {
        requireRequest(request);
        Expense expense = update(expenseId, userId, request.getCategoryId(),
                request.getAmount(), request.getDescription(), request.getExpenseDate(),
                request.hasWalletIdField(), request.getWalletId());
        return ExpenseResponse.fromEntity(expense);
    }

    private Expense update(Long expenseId, Long userId, Long categoryId,
                           BigDecimal amount, String description, LocalDate date,
                           boolean walletSpecified, Long requestedWalletId) {
        Expense expense = lockExpense(expenseId, userId);
        Category category = findCategory(categoryId);
        BigDecimal newCost = validateAmount(amount);
        String newDescription = validateDescription(description);
        LocalDate newDate = validateDate(date);

        // Validate before changing any managed fields. A query may auto-flush changes.
        Wallet oldWallet = expense.getWallet();
        Long oldId = oldWallet == null ? null : oldWallet.getId();
        Long newId = walletSpecified ? requestedWalletId : oldId;
        Wallet destination = validateChange(userId, oldId, newId, expense.getAmount(), newCost);

        expense.setWallet(destination);
        expense.setCategory(category);
        expense.setAmount(newCost);
        expense.setDescription(newDescription);
        expense.setExpenseDate(newDate);
        return expense;
    }

    private Wallet validateChange(Long userId, Long oldId, Long newId,
                                  BigDecimal oldCost, BigDecimal newCost) {
        if (newId == null) {
            if (oldId != null) lockActiveWallet(oldId, userId);
            return null;
        }

        if (newId.equals(oldId)) {
            // The current balance already includes the original expense.
            BigDecimal increase = newCost.subtract(oldCost);
            if (increase.signum() > 0) {
                return walletService.validateWalletForExpense(newId, userId, increase);
            }
            return lockActiveWallet(oldId, userId);
        }

        // For a transfer, lock both wallets in ascending ID order.
        if (oldId != null && oldId < newId) lockActiveWallet(oldId, userId);
        Wallet target = walletService.validateWalletForExpense(newId, userId, newCost);
        if (oldId != null && oldId > newId) lockActiveWallet(oldId, userId);
        return target;
    }

    // ---------- DELETE ----------

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public void deleteExpense(Long expenseId, Long userId) {
        Expense expense = lockExpense(expenseId, userId);
        if (expense.getWallet() != null) {
            lockActiveWallet(expense.getWallet().getId(), userId);
        }
        // The wallet balance uses SUM(expenses). No separate refund deposit is needed.
        expenseRepository.delete(expense);
    }

    private Expense lockExpense(Long expenseId, Long userId) {
        requireId(expenseId, "Expense id");
        requireId(userId, "User id");
        return expenseRepository.findOwnedForUpdate(expenseId, userId)
                .orElseThrow(() -> new NoSuchElementException("Expense not found"));
    }

    private Wallet lockActiveWallet(Long walletId, Long userId) {
        Wallet wallet = walletRepository.findByIdAndUserIdForUpdate(walletId, userId)
                .orElseThrow(() -> new NoSuchElementException("Wallet not found"));
        if (!wallet.isActive()) {
            throw new IllegalArgumentException("Wallet is closed");
        }
        return wallet;
    }

    private void requireRequest(ExpenseRequest request) {
        if (request == null) {
            throw new IllegalArgumentException("Expense request must not be null");
        }
    }

    // ---------- SUMMARY ----------

    @Transactional(readOnly = true)
    public BigDecimal getTotalExpenses(Long userId) {

        findUser(userId);

        BigDecimal total =
                expenseRepository.getTotalExpensesByUserId(userId);

        return total != null
                ? total
                : BigDecimal.ZERO.setScale(2);
    }

    @Transactional(readOnly = true)
    public long getExpenseCount(Long userId) {

        findUser(userId);

        return expenseRepository.countByUser_Id(userId);
    }

    @Transactional(readOnly = true)
    public ExpenseSummaryResponse getExpenseSummary(Long userId) {

        return new ExpenseSummaryResponse(getTotalExpenses(userId), getExpenseCount(userId));
    }

    // ---------- PRIVATE HELPERS ----------

    private User findUser(Long userId) {

        requireId(userId, "User id");

        return userRepository.findById(userId)
                .orElseThrow(() -> new NoSuchElementException(
                        "User not found with id: " + userId));
    }

    private Category findCategory(Long categoryId) {

        requireId(categoryId, "Category id");

        return categoryRepository.findById(categoryId)
                .orElseThrow(() -> new NoSuchElementException(
                        "Category not found with id: " + categoryId));
    }

    private Expense findOwnedExpense(Long expenseId, Long userId) {

        requireId(expenseId, "Expense id");
        findUser(userId);

        // Always check both expense id and owner id.
        return expenseRepository
                .findByIdAndUser_Id(expenseId, userId)
                .orElseThrow(() -> new NoSuchElementException(
                        "Expense not found with id: " + expenseId));
    }

    private void requireId(Long id, String label) {

        if (id == null || id <= 0) {
            throw new IllegalArgumentException(
                    label + " must be a positive number");
        }
    }

    private BigDecimal validateAmount(BigDecimal amount) {

        if (amount == null) {
            throw new IllegalArgumentException("Amount is required");
        }

        if (amount.compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException(
                    "Amount must be greater than zero");
        }

        if (amount.compareTo(MAX_AMOUNT) > 0) {
            throw new IllegalArgumentException(
                    "Amount exceeds the maximum allowed value");
        }

        try {
            return amount.setScale(2, RoundingMode.UNNECESSARY);
        } catch (ArithmeticException ex) {
            throw new IllegalArgumentException(
                    "Amount must have at most two decimal places", ex);
        }
    }

    private String validateDescription(String description) {

        if (description == null || description.isBlank()) {
            return null;
        }

        String trimmed = description.trim();

        if (trimmed.length() > MAX_DESCRIPTION_LENGTH) {
            throw new IllegalArgumentException(
                    "Description must not exceed 255 characters");
        }

        return trimmed;
    }

    private LocalDate validateDate(LocalDate expenseDate) {

        if (expenseDate == null) {
            throw new IllegalArgumentException(
                    "Expense date is required");
        }

        return expenseDate;
    }
}
