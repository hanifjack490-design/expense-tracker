package expensetracker.expense_tracker.service;

import expensetracker.expense_tracker.entity.Category;
import expensetracker.expense_tracker.entity.Expense;
import expensetracker.expense_tracker.entity.User;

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

@SpringBootTest
@Transactional
class ExpenseOwnershipIntegrationTest {

    @Autowired
    private ExpenseService expenseService;

    @Autowired
    private UserService userService;

    @Autowired
    private CategoryService categoryService;

    private User owner;
    private User otherUser;
    private Category category;
    private Expense expense;

    // Create temporary test data before every test.
    @BeforeEach
    void setUp() {

        String uniqueId = UUID.randomUUID().toString();

        owner = userService.registerUser(
                "Test Owner",
                "owner-" + uniqueId + "@example.com",
                "TestPass123"
        );

        otherUser = userService.registerUser(
                "Other User",
                "other-" + uniqueId + "@example.com",
                "TestPass456"
        );

        category = categoryService.createCategory(
                "Test Food " + uniqueId
        );

        expense = expenseService.createExpense(
                owner.getId(),
                category.getId(),
                new BigDecimal("100.00"),
                "Ownership test",
                LocalDate.of(2026, 12, 20)
        );
    }

    // Test 1: Owner can read their expense.
    @Test
    void ownerCanReadExpense() {

        Expense result = expenseService.getExpenseById(
                expense.getId(),
                owner.getId()
        );

        assertEquals(expense.getId(), result.getId());
        assertEquals(owner.getId(), result.getUser().getId());
    }

    // Test 2: Another user cannot read the expense.
    @Test
    void otherUserCannotReadExpense() {

        assertThrows(NoSuchElementException.class, () ->
                expenseService.getExpenseById(
                        expense.getId(),
                        otherUser.getId()
                )
        );
    }

    // Test 3: Another user cannot update the expense.
    @Test
    void otherUserCannotUpdateExpense() {

        assertThrows(NoSuchElementException.class, () ->
                expenseService.updateExpense(
                        expense.getId(),
                        otherUser.getId(),
                        category.getId(),
                        new BigDecimal("500.00"),
                        "Updated expense",
                        LocalDate.of(2026, 12, 20)
                )
        );
    }

    // Test 4: Another user cannot delete the expense.
    @Test
    void otherUserCannotDeleteExpense() {

        assertThrows(NoSuchElementException.class, () ->
                expenseService.deleteExpense(
                        expense.getId(),
                        otherUser.getId()
                )
        );
    }

    // Test 5: Other user's expense list must be empty.
    @Test
    void otherUserCannotSeeOwnersExpenses() {

        assertTrue(
                expenseService.getAllExpensesByUser(
                        otherUser.getId()
                ).isEmpty()
        );
    }
}