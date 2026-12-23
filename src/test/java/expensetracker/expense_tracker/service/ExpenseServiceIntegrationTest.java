
package expensetracker.expense_tracker.service;

import expensetracker.expense_tracker.entity.User;
import expensetracker.expense_tracker.entity.Category;
import expensetracker.expense_tracker.entity.Expense;

import jakarta.persistence.EntityManager;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.NONE)
@Transactional
class ExpenseServiceIntegrationTest {

    @Autowired
    private UserService userService;

    @Autowired
    private CategoryService categoryService;

    @Autowired
    private ExpenseService expenseService;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private EntityManager entityManager;

    @Test
    void testExpenseLifecycle() {

        // Step 1: Register a unique test user
        String email = UUID.randomUUID() + "@example.com";
        String password = "Demo@123";

        User user = userService.registerUser(
                "Test User", email, password);

        Long userId = user.getId();

        entityManager.flush();
        entityManager.clear();

        // Step 2: Verify stored password
        User savedUser = userService.getUserById(userId);

        assertNotEquals(password, savedUser.getPassword());

        assertTrue(passwordEncoder.matches(
                password, savedUser.getPassword()));

        System.out.println("User registration passed");

        // Step 3: Create a unique test category
        Category category = categoryService.createCategory(
                "Test Petrol " + UUID.randomUUID());

        Long categoryId = category.getId();

        // Step 4: Create an expense
        Expense expense = expenseService.createExpense(
                userId,
                categoryId,
                new BigDecimal("500.00"),
                "Bike petrol",
                LocalDate.of(2026, 12, 15));

        Long expenseId = expense.getId();

        entityManager.flush();
        entityManager.clear();

        // Step 5: Retrieve the expense from MySQL
        Expense savedExpense =
                expenseService.getExpenseById(expenseId, userId);

        assertEquals(new BigDecimal("500.00"),
                savedExpense.getAmount());

        System.out.println("Create and read expense passed");

        // Step 6: Update expense amount
        expenseService.updateExpense(
                expenseId,
                userId,
                categoryId,
                new BigDecimal("750.00"),
                "Updated petrol expense",
                LocalDate.of(2026, 12, 15));

        entityManager.flush();
        entityManager.clear();

        Expense updatedExpense =
                expenseService.getExpenseById(expenseId, userId);

        assertEquals(new BigDecimal("750.00"),
                updatedExpense.getAmount());

        System.out.println("Update expense passed");

        // Step 7: Check total spending and count
        BigDecimal total =
                expenseService.getTotalExpenses(userId);

        long count =
                expenseService.getExpenseCount(userId);

        assertEquals(0,
                new BigDecimal("750.00").compareTo(total));

        assertEquals(1L, count);

        System.out.println("Total expenses: " + total);
        System.out.println("Expense count: " + count);

        // Step 8: Delete the expense
        expenseService.deleteExpense(expenseId, userId);

        entityManager.flush();
        entityManager.clear();

        assertEquals(0L,
                expenseService.getExpenseCount(userId));

        assertTrue(expenseService
                .getAllExpensesByUser(userId).isEmpty());

        System.out.println("Delete expense passed");

        System.out.println("All lifecycle checks passed!");
    }
}
