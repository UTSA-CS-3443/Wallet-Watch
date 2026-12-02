
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;
import java.util.Map;

/** Operations exposed to the console UI (and later the JavaFX UI). */
public interface ExpenseOperations {
    Expense addExpense(double amount, String category, String description, LocalDate date);

    List<Expense> viewExpenses();

    /** Returns the matching expense, or null when an ID does not exist. */
    Expense getExpenseById(int id);

    /** Returns false when no expense has the requested ID. */
    boolean updateExpense(int id, double amount, String category,
                          String description, LocalDate date);

    /** Returns false when no expense has the requested ID. */
    boolean deleteExpense(int id);

    double getTotalSpent();

    double getTotalSpentByCategory(String category);

    double getTotalSpentForMonth(YearMonth month);

    Map<YearMonth, Double> getMonthlySpending();
}
