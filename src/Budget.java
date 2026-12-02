import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Model class storing the user's paycheck amount and the spending limit
 * for each category (Food, Bills, Miscellaneous).
 *
 * BudgetController (Person 2) reads and updates this object;
 * DataManager saves and loads it from budget.csv.
 */
public class Budget {
    private double paycheckAmount;
    private final Map<String, Double> categoryBudgets = new LinkedHashMap<>();

    /** Creates an empty budget: paycheck and every category limit start at 0. */
    public Budget() {
        this(0.0);
    }

    /** Creates a budget with a paycheck amount and 0 for every category limit. */
    public Budget(double paycheckAmount) {
        for (String category : WalletWatchCategories.all()) {
            categoryBudgets.put(category, 0.0);
        }
        setPaycheckAmount(paycheckAmount);
    }

    /** Creates a budget with the paycheck and all three category limits. */
    public Budget(double paycheckAmount, double food, double bills, double miscellaneous) {
        this(paycheckAmount);
        setCategoryBudget(WalletWatchCategories.FOOD, food);
        setCategoryBudget(WalletWatchCategories.BILLS, bills);
        setCategoryBudget(WalletWatchCategories.MISCELLANEOUS, miscellaneous);
    }

    /** Monthly income used for budget and savings summaries. */
    public double getPaycheckAmount() {
        return paycheckAmount;
    }

    public void setPaycheckAmount(double paycheckAmount) {
        this.paycheckAmount = requireNonNegative(paycheckAmount, "Paycheck amount");
    }

    /** Returns the planned spending limit for one category (case-insensitive). */
    public double getCategoryBudget(String category) {
        return categoryBudgets.get(WalletWatchCategories.normalize(category));
    }

    /** Sets the planned spending limit for one category (case-insensitive). */
    public void setCategoryBudget(String category, double limit) {
        String normalized = WalletWatchCategories.normalize(category);
        categoryBudgets.put(normalized, requireNonNegative(limit, "Budget amount"));
    }

    /** Read-only view of all category limits, in Food, Bills, Miscellaneous order. */
    public Map<String, Double> getCategoryBudgets() {
        return Collections.unmodifiableMap(new LinkedHashMap<>(categoryBudgets));
    }

    /** Sum of all category limits. */
    public double getTotalBudgeted() {
        double total = 0;
        for (double limit : categoryBudgets.values()) {
            total += limit;
        }
        return total;
    }

    private static double requireNonNegative(double value, String label) {
        if (!Double.isFinite(value) || value < 0) {
            throw new IllegalArgumentException(label + " must be zero or greater.");
        }
        return value;
    }

    @Override
    public String toString() {
        return "Budget{paycheck=" + paycheckAmount + ", categories=" + categoryBudgets + "}";
    }
}
