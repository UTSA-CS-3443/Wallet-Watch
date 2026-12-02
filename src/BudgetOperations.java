
import java.time.YearMonth;
import java.util.Map;

/** Budget and reporting operations visible to the UI. */
public interface BudgetOperations {
    double getPaycheckAmount();

    void updatePaycheckAmount(double amount);

    void updateCategoryBudget(String category, double limit);

    double getCategoryBudget(String category);

    double getSpentInCategory(String category);

    double getRemainingInCategory(String category);

    double getTotalSpent();

    double getRemainingPaycheck();

    Map<String, Double> getSpendingByCategory();

    double getMonthlySpending(YearMonth month);

    /** Estimates monthly savings assuming paycheckAmount is MONTHLY income. */
    double getMonthlySavingsEstimate(YearMonth month);

    Map<YearMonth, Double> getMonthlySavingsEstimates();
}
