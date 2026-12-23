package expensetracker.expense_tracker.service;

import expensetracker.expense_tracker.dto.AddFundsRequest;
import expensetracker.expense_tracker.dto.ExpenseRequest;
import expensetracker.expense_tracker.dto.WalletRequest;
import expensetracker.expense_tracker.dto.WalletResponse;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.NoSuchElementException;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.NONE)
@Transactional // Spring rolls back each test, including its test user and wallet.
class WalletServiceIntegrationTest {

    @Autowired private UserService users;
    @Autowired private CategoryService categories;
    @Autowired private WalletService wallets;
    @Autowired private ExpenseService expenses;
    @Autowired private EntityManager entityManager;

    private Long ownerId;
    private Long categoryId;
    private Long walletId;

    @BeforeEach
    void setUp() {
        ownerId = newUser();
        categoryId = categories.createCategory("Food " + UUID.randomUUID()).getId();
        walletId = open("Chennai Monthly", "6000.00");
    }

    @Test
    void openingBalanceIsAvailableImmediately() {
        checkBalance(walletId, "6000.00");
        assertEquals(1, wallets.getActiveWallets(ownerId).size());
    }

    @Test
    void depositIncreasesAvailableBalance() {
        wallets.addFunds(walletId, ownerId, deposit());
        checkBalance(walletId, "8000.00");
    }

    @Test
    void createEditAndDeleteRecalculateBalanceWithoutExtraDeposits() {
        wallets.addFunds(walletId, ownerId, deposit());
        Long id = spend("500.00");
        checkBalance(walletId, "7500.00");

        expenses.updateExpenseResponse(id, ownerId, expense("750.00", walletId));
        checkBalance(walletId, "7250.00");

        expenses.deleteExpense(id, ownerId);
        checkBalance(walletId, "8000.00");
        assertEquals(0L, expenses.getExpenseCount(ownerId));
        assertEquals(0, new BigDecimal("2000.00").compareTo(
                wallets.getWalletById(walletId, ownerId).totalDeposits()));
    }

    @Test
    void editCanUseTheExactRemainingBalance() {
        Long id = spend("5500.00");
        // Only the extra 500 should be checked against the remaining 500.
        expenses.updateExpenseResponse(id, ownerId, expense("6000.00", walletId));
        checkBalance(walletId, "0.00");
    }

    @Test
    void overspendingIsRejectedWithoutSavingAnExpense() {
        wallets.addFunds(walletId, ownerId, deposit());
        ExpenseRequest request = expense("9000.00", walletId);
        IllegalArgumentException error = assertThrows(IllegalArgumentException.class,
                () -> expenses.createExpenseResponse(ownerId, request));
        assertEquals("Insufficient wallet balance", error.getMessage());
        checkBalance(walletId, "8000.00");
        assertEquals(0L, expenses.getExpenseCount(ownerId));
    }

    @Test
    void rejectedEditKeepsTheOriginalExpense() {
        Long id = spend("500.00");
        checkBalance(walletId, "5500.00");
        ExpenseRequest request = expense("6000.01", walletId);
        IllegalArgumentException error = assertThrows(IllegalArgumentException.class,
                () -> expenses.updateExpenseResponse(id, ownerId, request));
        assertEquals("Insufficient wallet balance", error.getMessage());
        checkBalance(walletId, "5500.00");
    }

    @Test
    void anotherUserCannotReadTheWallet() {
        Long otherId = newUser();
        assertThrows(NoSuchElementException.class,
                () -> wallets.getWalletById(walletId, otherId));
    }

    @Test
    void anotherUserCannotSpendFromTheWallet() {
        Long otherId = newUser();
        ExpenseRequest request = expense("100.00", walletId);
        NoSuchElementException error = assertThrows(NoSuchElementException.class,
                () -> expenses.createExpenseResponse(otherId, request));
        assertEquals("Wallet not found", error.getMessage());
        checkBalance(walletId, "6000.00");
        assertEquals(0L, expenses.getExpenseCount(otherId));
    }

    @Test
    void closedWalletRejectsDeposits() {
        wallets.closeWallet(walletId, ownerId);
        checkBalance(walletId, "6000.00");
        assertTrue(wallets.getActiveWallets(ownerId).isEmpty());
        AddFundsRequest request = deposit();
        IllegalArgumentException error = assertThrows(IllegalArgumentException.class,
                () -> wallets.addFunds(walletId, ownerId, request));
        assertEquals("Wallet is closed", error.getMessage());
        checkBalance(walletId, "6000.00");
    }

    @Test
    void closedWalletRejectsExpenses() {
        wallets.closeWallet(walletId, ownerId);
        checkBalance(walletId, "6000.00");
        ExpenseRequest request = expense("100.00", walletId);
        IllegalArgumentException error = assertThrows(IllegalArgumentException.class,
                () -> expenses.createExpenseResponse(ownerId, request));
        assertEquals("Wallet is closed", error.getMessage());
        checkBalance(walletId, "6000.00");
    }

    @Test
    void movingAnExpenseRestoresSourceAndChargesDestination() {
        Long tripId = open("Ooty Trip", "10000.00");
        Long id = spend("500.00");
        checkBalance(walletId, "5500.00");
        expenses.updateExpenseResponse(id, ownerId, expense("750.00", tripId));
        checkBalance(walletId, "6000.00");
        checkBalance(tripId, "9250.00");
    }

    private Long newUser() {
        String email = UUID.randomUUID() + "@example.com";
        String password = "Test@9" + UUID.randomUUID().toString().substring(0, 8);
        return users.registerUser("Wallet Tester", email, password).getId();
    }

    private Long open(String name, String amount) {
        WalletRequest request = new WalletRequest();
        request.setName(name);
        request.setOpeningBalance(new BigDecimal(amount));
        return wallets.createWallet(ownerId, request).id();
    }

    private AddFundsRequest deposit() {
        AddFundsRequest request = new AddFundsRequest();
        request.setAmount(new BigDecimal("2000.00"));
        request.setDescription("Monthly funds");
        request.setTransactionDate(LocalDate.now());
        return request;
    }

    private ExpenseRequest expense(String amount, Long targetId) {
        ExpenseRequest request = new ExpenseRequest();
        request.setCategoryId(categoryId);
        request.setAmount(new BigDecimal(amount));
        request.setDescription("Lunch");
        request.setExpenseDate(LocalDate.now());
        request.setWalletId(targetId);
        return request;
    }

    private Long spend(String amount) {
        return expenses.createExpenseResponse(ownerId, expense(amount, walletId)).getId();
    }

    private void checkBalance(Long id, String expected) {
        // Force pending writes to MySQL and read again without cached entities.
        entityManager.flush();
        entityManager.clear();
        WalletResponse saved = wallets.getWalletById(id, ownerId);
        assertEquals(0, new BigDecimal(expected).compareTo(saved.remainingBalance()),
                () -> "Expected " + expected + ", got " + saved.remainingBalance());
    }
}
