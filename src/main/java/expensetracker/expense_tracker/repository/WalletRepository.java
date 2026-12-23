package expensetracker.expense_tracker.repository;

import expensetracker.expense_tracker.entity.Wallet;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface WalletRepository
        extends JpaRepository<Wallet, Long> {

    // Retrieve all wallets belonging to one user.
    // Newest wallets appear first.
    List<Wallet> findByUser_IdOrderByIdDesc(Long userId);

    // Retrieve wallets based on ACTIVE or CLOSED status.
    List<Wallet> findByUser_IdAndStatusOrderByIdDesc(
            Long userId,
            Wallet.Status status
    );

    // Retrieve a wallet only if it belongs to the user.
    Optional<Wallet> findByIdAndUser_Id(
            Long walletId,
            Long userId
    );

    // Lock the wallet during financial operations.
    // Helps prevent simultaneous updates from causing
    // incorrect balance calculations.
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
            SELECT w FROM Wallet w
            WHERE w.id = :walletId
            AND w.user.id = :userId
            """)
    Optional<Wallet> findByIdAndUserIdForUpdate(
            @Param("walletId") Long walletId,
            @Param("userId") Long userId
    );
}
