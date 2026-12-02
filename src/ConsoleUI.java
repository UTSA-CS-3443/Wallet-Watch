
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.format.DateTimeParseException;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Scanner;

/**
 * Console interface for the WalletWatch application.
 * Handles user input and displays information.
 */
public class ConsoleUI {
    private final Scanner input;
    private final ExpenseOperations expenses;
    private final BudgetOperations budgets;

    public ConsoleUI(Scanner input, ExpenseOperations expenses,
                     BudgetOperations budgets) {
        this.input = Objects.requireNonNull(input, "Scanner is required.");
        this.expenses = Objects.requireNonNull(expenses,
                "Expense controller is required.");
        this.budgets = Objects.requireNonNull(budgets,
                "Budget controller is required.");
    }

    /**
     * Displays the main menu and processes user selections.
     */
    public void start() {
        boolean running = true;

        while (running) {
            System.out.println("\n=== WalletWatch ===");
            System.out.println("1. Add expense");
            System.out.println("2. View expenses");
            System.out.println("3. Update expense");
            System.out.println("4. Delete expense");
            System.out.println("5. Set category budget");
            System.out.println("6. View budget summary");
            System.out.println("7. View monthly savings estimates");
            System.out.println("8. Exit");

            String choice = readLine("Choose an option: ");

            if (choice == null || choice.equals("8")) {
                running = false;
                continue;
            }

            try {
                switch (choice) {
                    case "1":
                        addExpense();
                        break;
                    case "2":
                        displayExpenses();
                        break;
                    case "3":
                        updateExpense();
                        break;
                    case "4":
                        deleteExpense();
                        break;
                    case "5":
                        setBudget();
                        break;
                    case "6":
                        displayBudgetSummary();
                        break;
                    case "7":
                        displayMonthlySavings();
                        break;
                    default:
                        System.out.println(
                                "Please enter a number from 1 to 8.");
                }
            } catch (IllegalArgumentException | IllegalStateException e) {
                System.out.println(
                        "Unable to complete request: " + e.getMessage());
            }
        }

        System.out.println("Goodbye!");
    }

    /**
     * Creates a new expense using user input.
     */
    private void addExpense() {
        String description = readRequired("Description: ");
        if (description == null) return;

        String category = readRequired(
                "Category (Food, Bills, Miscellaneous): ");
        if (category == null) return;

        Double amount = readAmount("Amount: $", false);
        if (amount == null) return;

        LocalDate date = readDate(
                "Date (YYYY-MM-DD, blank for today): ");
        if (date == null) return;

        Expense created = expenses.addExpense(
                amount, category, description, date);

        System.out.println(
                "Expense added with ID " + created.getId() + ".");
    }

    /**
     * Displays all saved expenses.
     */
    private void displayExpenses() {
        List<Expense> all = expenses.viewExpenses();

        System.out.println("\n=== Expenses ===");

        if (all.isEmpty()) {
            System.out.println("No expenses recorded.");
            return;
        }

        System.out.printf(
                "%-5s %-12s %-18s %-27s %12s%n",
                "ID", "Date", "Category", "Description", "Amount");

        for (Expense expense : all) {
            System.out.printf(
                    Locale.US,
                    "%-5d %-12s %-18s %-27s $%11.2f%n",
                    expense.getId(),
                    expense.getDate(),
                    expense.getCategory(),
                    expense.getDescription(),
                    expense.getAmount());
        }

        System.out.printf(
                Locale.US,
                "Total spent: $%.2f%n",
                expenses.getTotalSpent());
    }

    /**
     * Updates an existing expense using its ID.
     */
    private void updateExpense() {
        Integer id = readPositiveId("Expense ID to update: ");
        if (id == null) return;

        Expense old = expenses.getExpenseById(id);

        if (old == null) {
            System.out.println(
                    "No expense found with ID " + id + ".");
            return;
        }

        System.out.println(
                "Updating: " + old.getDescription()
                        + " ($" + old.getAmount() + ")");

        String description = readRequired("New description: ");
        if (description == null) return;

        String category = readRequired(
                "New category (Food, Bills, Miscellaneous): ");
        if (category == null) return;

        Double amount = readAmount("New amount: $", false);
        if (amount == null) return;

        LocalDate date = readDate(
                "New date (YYYY-MM-DD, blank for today): ");
        if (date == null) return;

        if (expenses.updateExpense(
                id, amount, category, description, date)) {
            System.out.println("Expense updated.");
        }
    }

    /**
     * Deletes an expense using its ID.
     */
    private void deleteExpense() {
        Integer id = readPositiveId("Expense ID to delete: ");
        if (id == null) return;

        if (expenses.deleteExpense(id)) {
            System.out.println("Expense deleted.");
        } else {
            System.out.println(
                    "No expense found with ID " + id + ".");
        }
    }

    /**
     * Updates the spending limit for a category.
     */
    private void setBudget() {
        String category = readRequired(
                "Category (Food, Bills, Miscellaneous): ");
        if (category == null) return;

        Double amount = readAmount("Budget limit: $", true);
        if (amount == null) return;

        budgets.updateCategoryBudget(category, amount);

        System.out.println("Budget updated.");
    }

    /**
     * Displays category budgets, spending, and remaining money.
     */
    private void displayBudgetSummary() {
        System.out.println("\n=== Budget Summary ===");

        System.out.printf(
                "%-18s %12s %12s %12s%n",
                "Category", "Budget", "Spent", "Remaining");

        for (String category : WalletWatchCategories.all()) {
            System.out.printf(
                    Locale.US,
                    "%-18s $%11.2f $%11.2f $%11.2f%n",
                    category,
                    budgets.getCategoryBudget(category),
                    budgets.getSpentInCategory(category),
                    budgets.getRemainingInCategory(category));
        }

        System.out.printf(
                Locale.US,
                "Monthly income: $%.2f%n",
                budgets.getPaycheckAmount());

        System.out.printf(
                Locale.US,
                "Total spent: $%.2f%n",
                budgets.getTotalSpent());

        System.out.printf(
                Locale.US,
                "Remaining income: $%.2f%n",
                budgets.getRemainingPaycheck());
    }

    /**
     * Displays estimated monthly savings based on expenses.
     */
    private void displayMonthlySavings() {
        Map<YearMonth, Double> estimates =
                budgets.getMonthlySavingsEstimates();

        System.out.println("\n=== Monthly Savings Estimates ===");

        if (estimates.isEmpty()) {
            System.out.println(
                    "No expenses available for monthly reporting.");
            return;
        }

        for (Map.Entry<YearMonth, Double> entry
                : estimates.entrySet()) {

            System.out.printf(
                    Locale.US,
                    "%s: spent $%.2f, estimated savings $%.2f%n",
                    entry.getKey(),
                    budgets.getMonthlySpending(entry.getKey()),
                    entry.getValue());
        }

        System.out.println(
                "Estimates assume the configured paycheck amount "
                        + "is monthly income.");
    }

    /**
     * Reads a line of input from the user.
     */
    private String readLine(String prompt) {
        System.out.print(prompt);

        return input.hasNextLine()
                ? input.nextLine().trim()
                : null;
    }

    /**
     * Requires the user to enter nonempty text.
     */
    private String readRequired(String prompt) {
        while (true) {
            String value = readLine(prompt);

            if (value == null || !value.isEmpty()) {
                return value;
            }

            System.out.println("This field cannot be empty.");
        }
    }

    /**
     * Reads and validates a monetary amount.
     */
    private Double readAmount(String prompt, boolean allowZero) {
        while (true) {
            String value = readLine(prompt);
            if (value == null) return null;

            try {
                double amount = Double.parseDouble(value);

                if (Double.isFinite(amount)
                        && (amount > 0
                        || (allowZero && amount == 0))) {
                    return amount;
                }

            } catch (NumberFormatException ignored) {
                // Ask the user to enter a valid number.
            }

            System.out.println(allowZero
                    ? "Enter a valid amount of zero or more."
                    : "Enter a valid amount greater than zero.");
        }
    }

    /**
     * Reads and validates an expense ID.
     */
    private Integer readPositiveId(String prompt) {
        while (true) {
            String value = readLine(prompt);
            if (value == null) return null;

            try {
                int id = Integer.parseInt(value);

                if (id > 0) {
                    return id;
                }

            } catch (NumberFormatException ignored) {
                // Ask the user to enter a valid ID.
            }

            System.out.println(
                    "Enter a positive whole-number expense ID.");
        }
    }

    /**
     * Reads a date or uses today's date if left blank.
     */
    private LocalDate readDate(String prompt) {
        while (true) {
            String value = readLine(prompt);
            if (value == null) return null;

            if (value.isEmpty()) {
                return LocalDate.now();
            }

            try {
                return LocalDate.parse(value);

            } catch (DateTimeParseException ignored) {
                System.out.println(
                        "Enter a valid date in YYYY-MM-DD format.");
            }
        }
    }
}