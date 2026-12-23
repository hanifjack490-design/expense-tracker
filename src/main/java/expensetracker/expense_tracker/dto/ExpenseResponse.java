package expensetracker.expense_tracker.dto;

import expensetracker.expense_tracker.entity.Expense;
import expensetracker.expense_tracker.entity.Wallet;

import java.math.BigDecimal;
import java.time.LocalDate;

public class ExpenseResponse {

    private Long id;
    private Long categoryId;
    private String categoryName;
    private BigDecimal amount;
    private String description;
    private LocalDate expenseDate;

    // Optional wallet details.
    private Long walletId;
    private String walletName;

    // No-argument constructor.
    public ExpenseResponse() {
    }

    // Existing constructor for backward compatibility.
    public ExpenseResponse(Long id, Long categoryId,
                           String categoryName,
                           BigDecimal amount, String description,
                           LocalDate expenseDate) {

        this.id = id;
        this.categoryId = categoryId;
        this.categoryName = categoryName;
        this.amount = amount;
        this.description = description;
        this.expenseDate = expenseDate;
    }

    // Convert Expense entity into a safe response DTO.
    public static ExpenseResponse fromEntity(Expense expense) {

        if (expense == null) {
            throw new IllegalArgumentException(
                    "Expense must not be null");
        }

        ExpenseResponse response = new ExpenseResponse(
                expense.getId(),
                expense.getCategory().getId(),
                expense.getCategory().getName(),
                expense.getAmount(),
                expense.getDescription(),
                expense.getExpenseDate()
        );

        // Include wallet details only when linked.
        Wallet wallet = expense.getWallet();

        if (wallet != null) {
            response.setWalletId(wallet.getId());
            response.setWalletName(wallet.getName());
        }

        return response;
    }

    // ---------- GETTERS AND SETTERS ----------

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Long getCategoryId() {
        return categoryId;
    }

    public void setCategoryId(Long categoryId) {
        this.categoryId = categoryId;
    }

    public String getCategoryName() {
        return categoryName;
    }

    public void setCategoryName(String categoryName) {
        this.categoryName = categoryName;
    }

    public BigDecimal getAmount() {
        return amount;
    }

    public void setAmount(BigDecimal amount) {
        this.amount = amount;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public LocalDate getExpenseDate() {
        return expenseDate;
    }

    public void setExpenseDate(LocalDate expenseDate) {
        this.expenseDate = expenseDate;
    }

    public Long getWalletId() {
        return walletId;
    }

    public void setWalletId(Long walletId) {
        this.walletId = walletId;
    }

    public String getWalletName() {
        return walletName;
    }

    public void setWalletName(String walletName) {
        this.walletName = walletName;
    }
}