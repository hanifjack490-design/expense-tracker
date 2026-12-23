package expensetracker.expense_tracker.repository;

import expensetracker.expense_tracker.entity.Expense;
import jakarta.persistence.LockModeType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

@Repository
public interface ExpenseRepository extends JpaRepository<Expense, Long> {

    // Fetch both relationships used by ExpenseResponse. Wallet is optional.
    @EntityGraph(attributePaths = {"category", "wallet"})
    List<Expense> findByUser_Id(Long userId);

    @EntityGraph(attributePaths = {"category", "wallet"})
    Page<Expense> findByUser_Id(Long userId, Pageable pageable);

    @EntityGraph(attributePaths = {"category", "wallet"})
    List<Expense> findByUser_IdAndCategory_Id(Long userId, Long categoryId);

    @EntityGraph(attributePaths = {"category", "wallet"})
    List<Expense> findByUser_IdAndExpenseDateBetween(
            Long userId, LocalDate startDate, LocalDate endDate);

    Optional<Expense> findByIdAndUser_Id(Long id, Long userId);

    // Serialize edits and deletes of the same expense before reading its old cost.
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT e FROM Expense e WHERE e.id = :expenseId AND e.user.id = :userId")
    Optional<Expense> findOwnedForUpdate(
            @Param("expenseId") Long expenseId, @Param("userId") Long userId);

    long countByUser_Id(Long userId);

    @Query("SELECT COALESCE(SUM(e.amount), 0) FROM Expense e WHERE e.user.id = :userId")
    BigDecimal getTotalExpensesByUserId(@Param("userId") Long userId);

    @Query("""
            SELECT COALESCE(SUM(e.amount), 0)
            FROM Expense e
            WHERE e.wallet.id = :walletId AND e.user.id = :userId
            """)
    BigDecimal getTotalExpensesByWalletId(
            @Param("walletId") Long walletId, @Param("userId") Long userId);

    @EntityGraph(attributePaths = {"category", "wallet"})
    Page<Expense> findByWallet_IdAndUser_IdOrderByExpenseDateDescIdDesc(
            Long walletId, Long userId, Pageable pageable);
}
