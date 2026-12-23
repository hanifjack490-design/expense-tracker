package expensetracker.expense_tracker.repository;

import expensetracker.expense_tracker.entity.WalletTransaction;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.util.List;

@Repository
public interface WalletTransactionRepository
        extends JpaRepository<WalletTransaction, Long> {

    // Retrieve the wallet's deposit history.
    // Only the wallet owner can access these records.
    List<WalletTransaction>
    findByWallet_IdAndWallet_User_IdOrderByTransactionDateDescIdDesc(
            Long walletId,
            Long userId
    );

    // Calculate total additional funds deposited.
    // Return zero when no deposits exist.
    @Query("""
            SELECT COALESCE(SUM(t.amount), 0)
            FROM WalletTransaction t
            WHERE t.wallet.id = :walletId
            AND t.wallet.user.id = :userId
            """)
    BigDecimal getTotalDeposits(
            @Param("walletId") Long walletId,
            @Param("userId") Long userId
    );
}