package expensetracker.expense_tracker.dto;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.time.LocalDate;

public class ExpenseRequest {
    @NotNull(message = "Category ID is required")
    @Positive(message = "Category ID must be a positive number")
    private Long categoryId;

    @Positive(message = "Wallet ID must be a positive number")
    private Long walletId;

    // Updates distinguish an absent JSON field from an explicit null.
    private transient boolean walletIdProvided;

    @NotNull(message = "Amount is required")
    @Positive(message = "Amount must be greater than zero")
    @DecimalMax(value = "99999999.99", message = "Amount must not exceed 99999999.99")
    private BigDecimal amount;

    @Size(max = 255, message = "Description must not exceed 255 characters")
    private String description;

    @NotNull(message = "Expense date is required")
    private LocalDate expenseDate;

    public ExpenseRequest() {}

    public ExpenseRequest(Long categoryId, BigDecimal amount,
                          String description, LocalDate expenseDate) {
        this.categoryId = categoryId;
        this.amount = amount;
        this.description = description;
        this.expenseDate = expenseDate;
    }

    public Long getCategoryId() { return categoryId; }
    public void setCategoryId(Long categoryId) { this.categoryId = categoryId; }

    public Long getWalletId() { return walletId; }
    public void setWalletId(Long walletId) {
        this.walletId = walletId;
        this.walletIdProvided = true;
    }
    public boolean hasWalletIdField() { return walletIdProvided; }

    public BigDecimal getAmount() { return amount; }
    public void setAmount(BigDecimal amount) { this.amount = amount; }

    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }

    public LocalDate getExpenseDate() { return expenseDate; }
    public void setExpenseDate(LocalDate expenseDate) { this.expenseDate = expenseDate; }
}
