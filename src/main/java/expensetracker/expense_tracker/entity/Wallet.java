package expensetracker.expense_tracker.entity;

import jakarta.persistence.*;

import java.math.BigDecimal;
import java.time.Instant;

@Entity
@Table(name = "wallets")
public class Wallet {

    // Possible wallet statuses.
    public enum Status {
        ACTIVE,
        CLOSED
    }

    // Automatically generated wallet ID.
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    // One user can own multiple wallets.
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false,
            updatable = false)
    private User user;

    // Example: Chennai Monthly or Ooty Trip.
    @Column(name = "name", nullable = false, length = 100)
    private String name;

    // Starting amount of the wallet.
    @Column(name = "opening_balance", nullable = false,
            precision = 12, scale = 2, updatable = false)
    private BigDecimal openingBalance;

    // Wallet is active when created.
    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 10)
    private Status status = Status.ACTIVE;

    // Wallet creation timestamp.
    @Column(name = "created_at", nullable = false,
            updatable = false)
    private Instant createdAt;

    // Closing timestamp remains null until closed.
    @Column(name = "closed_at")
    private Instant closedAt;

    // Required by JPA.
    protected Wallet() {
    }

    // Constructor for creating a new wallet.
    public Wallet(User user, String name,
                  BigDecimal openingBalance) {

        if (user == null) {
            throw new IllegalArgumentException(
                    "Wallet owner is required");
        }

        if (name == null || name.isBlank()
                || name.trim().length() > 100) {
            throw new IllegalArgumentException(
                    "Wallet name must contain 1 to 100 characters");
        }

        if (openingBalance == null
                || openingBalance.signum() < 0
                || openingBalance.scale() > 2
                || openingBalance.compareTo(
                        new BigDecimal("9999999999.99")) > 0) {
            throw new IllegalArgumentException(
                    "Invalid opening balance");
        }

        this.user = user;
        this.name = name.trim();
        this.openingBalance = openingBalance;
    }

    // Automatically set creation time before inserting.
    @PrePersist
    protected void onCreate() {
        this.createdAt = Instant.now();
    }

    // Close an active wallet.
    public void closeWallet() {
        if (status == Status.CLOSED) {
            throw new IllegalStateException(
                    "Wallet is already closed");
        }

        this.status = Status.CLOSED;
        this.closedAt = Instant.now();
    }

    // Check whether the wallet is active.
    public boolean isActive() {
        return status == Status.ACTIVE;
    }

    // Getters.
    public Long getId() {
        return id;
    }

    public User getUser() {
        return user;
    }

    public String getName() {
        return name;
    }

    public BigDecimal getOpeningBalance() {
        return openingBalance;
    }

    public Status getStatus() {
        return status;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public Instant getClosedAt() {
        return closedAt;
    }
}