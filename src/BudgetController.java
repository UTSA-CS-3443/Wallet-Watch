
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.YearMonth;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Coordinates the user's budget with their expense records.
 *
 * This class does not print to the console or save files. It uses Budget
 * (Person 1) and ExpenseOperations (Person 2) to supply numbers to the UI.
 */
public class BudgetController implements BudgetOperations {
    private final Budget budget;
    private final ExpenseOperations expenseController;

    public BudgetController(Budget budget, ExpenseOperations expenseController) {
        if (budget == null || expenseController == null) {
            throw new IllegalArgumentException("Budget and expense controller are required.");
        }
        this.budget = budget;
        this.expenseController = expenseController;
    }

    @Override
    public double getPaycheckAmount() {
        return budget.getPaycheckAmount();
    }

    /** UPDATE: changes the monthly income used for prototype summaries. */
    @Override
    public void updatePaycheckAmount(double amount) {
        budget.setPaycheckAmount(validateNonnegativeMoney(amount));
    }

    /** UPDATE: changes the planned spending limit for one category. */
    @Override
    public void updateCategoryBudget(String category, double limit) {
        budget.setCategoryBudget(WalletWatchCategories.normalize(category),
                validateNonnegativeMoney(limit));
    }

    @Override
    public double getCategoryBudget(String category) {
        return budget.getCategoryBudget(WalletWatchCategories.normalize(category));
    }

    @Override
    public double getSpentInCategory(String category) {
        return expenseController.getTotalSpentByCategory(category);
    }

    /** Can be negative if the user has gone over the category limit. */
    @Override
    public double getRemainingInCategory(String category) {
        return subtractMoney(getCategoryBudget(category), getSpentInCategory(category));
    }

    @Override
    public double getTotalSpent() {
        return expenseController.getTotalSpent();
    }

    /** Can be negative when expenses are greater than the paycheck amount. */
    @Override
    public double getRemainingPaycheck() {
        return subtractMoney(getPaycheckAmount(), getTotalSpent());
    }

    @Override
    public Map<String, Double> getSpendingByCategory() {
        Map<String, Double> result = new LinkedHashMap<>();
        for (String category : WalletWatchCategories.all()) {
            result.put(category, getSpentInCategory(category));
        }
        return Collections.unmodifiableMap(result);
    }

    @Override
    public double getMonthlySpending(YearMonth month) {
        return expenseController.getTotalSpentForMonth(month);
    }

    /**
     * Month-by-month estimate: one paycheckAmount is assumed to represent
     * each MONTH'S income. This is NOT an actual bank savings account balance.
     * A negative result indicates that spending exceeded monthly income.
     */
    @Override
    public double getMonthlySavingsEstimate(YearMonth month) {
        return subtractMoney(getPaycheckAmount(), getMonthlySpending(month));
    }

    /** Returns months with recorded spending, sorted oldest to newest. */
    @Override
    public Map<YearMonth, Double> getMonthlySavingsEstimates() {
        Map<YearMonth, Double> result = new LinkedHashMap<>();
        for (YearMonth month : expenseController.getMonthlySpending().keySet()) {
            result.put(month, getMonthlySavingsEstimate(month));
        }
        return Collections.unmodifiableMap(result);
    }

    private static double validateNonnegativeMoney(double value) {
        if (!Double.isFinite(value) || value < 0) {
            throw new IllegalArgumentException("Budget amount must be zero or greater.");
        }
        return BigDecimal.valueOf(value).setScale(2, RoundingMode.HALF_UP).doubleValue();
    }

    private static double subtractMoney(double a, double b) {
        return BigDecimal.valueOf(a).subtract(BigDecimal.valueOf(b)).doubleValue();
    }
}

