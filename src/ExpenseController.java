
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

/**
 * Implements WalletWatch expense CRUD without console prompts or file I/O.
 *
 * DataManager (Person 1) supplies loaded expenses to the constructor and saves
 * the current viewExpenses() list after changes or when the application exits.
 * ConsoleUI (Person 3) calls these methods in response to the menu options.
 */
public class ExpenseController implements ExpenseOperations {
    private final Map<Integer, Expense> expensesById = new LinkedHashMap<>();
    private int nextId = 1;

    public ExpenseController() {
        this(Collections.emptyList());
    }

    public ExpenseController(Collection<Expense> loadedExpenses) {
        if (loadedExpenses == null) {
            throw new IllegalArgumentException("Loaded expenses cannot be null.");
        }
        for (Expense expense : loadedExpenses) {
            if (expense == null || expense.getId() < 1) {
                throw new IllegalArgumentException("A loaded expense has an invalid ID.");
            }
            if (expensesById.containsKey(expense.getId())) {
                throw new IllegalArgumentException("Duplicate expense ID: " + expense.getId());
            }
            Expense validated = buildExpense(expense.getId(), expense.getAmount(),
                    expense.getCategory(), expense.getDescription(), expense.getDate());
            expensesById.put(validated.getId(), validated);
            if (expense.getId() >= nextId) {
                // Integer.MAX_VALUE is checked when someone tries to add an expense.
                nextId = expense.getId() == Integer.MAX_VALUE ? Integer.MAX_VALUE : expense.getId() + 1;
            }
        }
    }

    /** CREATE: adds an expense and generates a unique ID. */
    @Override
    public Expense addExpense(double amount, String category, String description, LocalDate date) {
        if (nextId == Integer.MAX_VALUE && expensesById.containsKey(nextId)) {
            throw new IllegalStateException("No more expense IDs are available.");
        }
        Expense expense = buildExpense(nextId, amount, category, description, date);
        expensesById.put(nextId, expense);
        if (nextId < Integer.MAX_VALUE) {
            nextId++;
        }
        return copy(expense);
    }

    /** READ: returns a safe copy of expenses in ID order. */
    @Override
    public List<Expense> viewExpenses() {
        List<Expense> result = new ArrayList<>();
        for (Expense expense : expensesById.values()) {
            result.add(copy(expense));
        }
        result.sort(Comparator.comparingInt(Expense::getId));
        return Collections.unmodifiableList(result);
    }

    /** READ: finds one expense by its ID; returns null if not found. */
    @Override
    public Expense getExpenseById(int id) {
        Expense expense = expensesById.get(id);
        return expense == null ? null : copy(expense);
    }

    /** UPDATE: changes an expense while keeping the same unique ID. */
    @Override
    public boolean updateExpense(int id, double amount, String category,
                                 String description, LocalDate date) {
        if (!expensesById.containsKey(id)) {
            return false;
        }
        Expense replacement = buildExpense(id, amount, category, description, date);
        expensesById.put(id, replacement);
        return true;
    }

    /** DELETE: permanently removes an expense from the current in-memory list. */
    @Override
    public boolean deleteExpense(int id) {
        return expensesById.remove(id) != null;
    }

    @Override
    public double getTotalSpent() {
        BigDecimal total = BigDecimal.ZERO;
        for (Expense expense : expensesById.values()) {
            total = total.add(BigDecimal.valueOf(expense.getAmount()));
        }
        return total.doubleValue();
    }

    @Override
    public double getTotalSpentByCategory(String category) {
        String normalized = WalletWatchCategories.normalize(category);
        BigDecimal total = BigDecimal.ZERO;
        for (Expense expense : expensesById.values()) {
            if (normalized.equals(expense.getCategory())) {
                total = total.add(BigDecimal.valueOf(expense.getAmount()));
            }
        }
        return total.doubleValue();
    }

    @Override
    public double getTotalSpentForMonth(YearMonth month) {
        requireMonth(month);
        BigDecimal total = BigDecimal.ZERO;
        for (Expense expense : expensesById.values()) {
            if (YearMonth.from(expense.getDate()).equals(month)) {
                total = total.add(BigDecimal.valueOf(expense.getAmount()));
            }
        }
        return total.doubleValue();
    }

    /** READ: totals organized chronologically for a savings/history report. */
    @Override
    public Map<YearMonth, Double> getMonthlySpending() {
        Map<YearMonth, BigDecimal> totals = new TreeMap<>();
        for (Expense expense : expensesById.values()) {
            YearMonth month = YearMonth.from(expense.getDate());
            totals.merge(month, BigDecimal.valueOf(expense.getAmount()), BigDecimal::add);
        }
        Map<YearMonth, Double> result = new LinkedHashMap<>();
        for (Map.Entry<YearMonth, BigDecimal> entry : totals.entrySet()) {
            result.put(entry.getKey(), entry.getValue().doubleValue());
        }
        return Collections.unmodifiableMap(result);
    }

    private static Expense buildExpense(int id, double amount, String category,
                                        String description, LocalDate date) {
        if (id < 1) {
            throw new IllegalArgumentException("Expense ID must be positive.");
        }
        double validatedAmount = validatePositiveMoney(amount);
        String validatedCategory = WalletWatchCategories.normalize(category);
        if (description == null || description.trim().isEmpty()) {
            throw new IllegalArgumentException("Description cannot be blank.");
        }
        if (date == null) {
            throw new IllegalArgumentException("Date is required.");
        }
        return new Expense(id, validatedAmount, validatedCategory, description.trim(), date);
    }

    private static Expense copy(Expense expense) {
        return new Expense(expense.getId(), expense.getAmount(), expense.getCategory(),
                expense.getDescription(), expense.getDate());
    }

    private static double validatePositiveMoney(double value) {
        if (!Double.isFinite(value) || value <= 0) {
            throw new IllegalArgumentException("Expense amount must be greater than zero.");
        }
        BigDecimal cents = BigDecimal.valueOf(value).setScale(2, RoundingMode.HALF_UP);
        if (cents.signum() <= 0) {
            throw new IllegalArgumentException("Expense amount must be at least $0.01.");
        }
        return cents.doubleValue();
    }

    private static void requireMonth(YearMonth month) {
        if (month == null) {
            throw new IllegalArgumentException("Month is required.");
        }
    }
}
