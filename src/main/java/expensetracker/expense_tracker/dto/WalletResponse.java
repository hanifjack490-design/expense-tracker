package expensetracker.expense_tracker.dto;

import expensetracker.expense_tracker.entity.Wallet;

import java.math.BigDecimal;
import java.time.Instant;

public record WalletResponse(
        Long id,
        String name,
        BigDecimal openingBalance,
        BigDecimal totalDeposits,
        BigDecimal totalExpenses,
        BigDecimal remainingBalance,
        Wallet.Status status,
        Instant createdAt,
        Instant closedAt
) {
    public static WalletResponse fromEntity(
            Wallet wallet,
            BigDecimal totalDeposits,
            BigDecimal totalExpenses) {

        // Calculate the available wallet balance.
        BigDecimal remainingBalance = wallet.getOpeningBalance()
                .add(totalDeposits)
                .subtract(totalExpenses);

        return new WalletResponse(
                wallet.getId(),
                wallet.getName(),
                wallet.getOpeningBalance(),
                totalDeposits,
                totalExpenses,
                remainingBalance,
                wallet.getStatus(),
                wallet.getCreatedAt(),
                wallet.getClosedAt()
        );
    }
}