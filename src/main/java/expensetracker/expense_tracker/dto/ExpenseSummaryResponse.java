package expensetracker.expense_tracker.dto;

import java.math.BigDecimal;

public class ExpenseSummaryResponse {

    private final BigDecimal totalExpenses;
    private final long expenseCount;

    public ExpenseSummaryResponse(BigDecimal totalExpenses,
                                  long expenseCount) {
        this.totalExpenses = totalExpenses;
        this.expenseCount = expenseCount;
    }

    public BigDecimal getTotalExpenses() {
        return totalExpenses;
    }

    public long getExpenseCount() {
        return expenseCount;
    }
}