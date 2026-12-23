package expensetracker.expense_tracker.entity;

import jakarta.persistence.*;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;

@Entity
@Table(name = "wallet_transactions")
public class WalletTransaction {

    // Unique transaction ID.
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    // One wallet can have multiple transactions.
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "wallet_id",
            nullable = false, updatable = false)
    private Wallet wallet;

    // Additional money deposited into the wallet.
    @Column(name = "amount", nullable = false,
            precision = 12, scale = 2, updatable = false)
    private BigDecimal amount;

    // Example: Money received from family.
    @Column(name = "description", length = 255,
            updatable = false)
    private String description;

    // Actual date of the transaction.
    @Column(name = "transaction_date",
            nullable = false, updatable = false)
    private LocalDate transactionDate;

    // Timestamp when the record was created.
    @Column(name = "created_at",
            nullable = false, updatable = false)
    private Instant createdAt;

    // Required by JPA.
    protected WalletTransaction() {
    }

    // Constructor for adding funds.
    public WalletTransaction(
            Wallet wallet,
            BigDecimal amount,
            String description,
            LocalDate transactionDate) {

        if (wallet == null) {
            throw new IllegalArgumentException(
                    "Wallet is required");
        }

        // Closed wallets cannot receive additional funds.
        if (!wallet.isActive()) {
            throw new IllegalStateException(
                    "Cannot add funds to a closed wallet");
        }

        // Amount must be positive and fit DECIMAL(12,2).
        if (amount == null
                || amount.signum() <= 0
                || amount.scale() > 2
                || amount.compareTo(
                    new BigDecimal("9999999999.99")) > 0) {

            throw new IllegalArgumentException(
                    "Invalid transaction amount");
        }

        // Description is optional.
        if (description != null
                && description.trim().length() > 255) {

            throw new IllegalArgumentException(
                    "Description cannot exceed 255 characters");
        }

        if (transactionDate == null) {
            throw new IllegalArgumentException(
                    "Transaction date is required");
        }

        this.wallet = wallet;
        this.amount = amount;
        this.description = description == null
                ? null : description.trim();
        this.transactionDate = transactionDate;
    }

    // Set creation time automatically.
    @PrePersist
    protected void onCreate() {
        this.createdAt = Instant.now();
    }

    // Getters.
    public Long getId() {
        return id;
    }

    public Wallet getWallet() {
        return wallet;
    }

    public BigDecimal getAmount() {
        return amount;
    }

    public String getDescription() {
        return description;
    }

    public LocalDate getTransactionDate() {
        return transactionDate;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }
}