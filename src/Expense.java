import java.time.LocalDate;
import java.util.Locale;
import java.util.Objects;

/**
 * Model class representing one spending record in WalletWatch.
 *
 * Expense is immutable: ExpenseController builds a new Expense object whenever
 * an expense is edited, so only getters are provided (encapsulation).
 * Input validation is handled by ExpenseController (Person 2) and DataManager.
 */
public class Expense {
    private final int id;
    private final double amount;
    private final String category;
    private final String description;
    private final LocalDate date;

    /** Creates an expense with all five required fields. */
    public Expense(int id, double amount, String category, String description, LocalDate date) {
        this.id = id;
        this.amount = amount;
        this.category = category;
        this.description = description;
        this.date = date;
    }

    /** Unique ID assigned by ExpenseController. */
    public int getId() {
        return id;
    }

    /** Amount spent in dollars. */
    public double getAmount() {
        return amount;
    }

    /** One of the categories in WalletWatchCategories (Food, Bills, Miscellaneous). */
    public String getCategory() {
        return category;
    }

    /** Short text describing the purchase. */
    public String getDescription() {
        return description;
    }

    /** Date the expense happened. */
    public LocalDate getDate() {
        return date;
    }

    @Override
    public String toString() {
        return String.format(Locale.US, "#%d | %s | %s | $%.2f | %s",
                id, date, category, amount, description);
    }

    @Override
    public boolean equals(Object other) {
        if (this == other) return true;
        if (!(other instanceof Expense)) return false;
        Expense that = (Expense) other;
        return id == that.id
                && Double.compare(amount, that.amount) == 0
                && Objects.equals(category, that.category)
                && Objects.equals(description, that.description)
                && Objects.equals(date, that.date);
    }

    @Override
    public int hashCode() {
        return Objects.hash(id, amount, category, description, date);
    }
}
