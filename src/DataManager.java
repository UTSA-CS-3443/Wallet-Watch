import java.io.BufferedReader;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * Handles all file I/O for WalletWatch (data layer).
 *
 * - expenses.csv : one row per expense (id, amount, category, description, date)
 * - budget.csv   : paycheck amount + one limit per category
 *
 * Controllers never touch files; they receive data from DataManager at startup
 * and DataManager saves their data after changes or when the app exits.
 * Invalid rows are skipped and recorded in getWarnings() instead of crashing the app.
 */
public class DataManager {
    public static final String DEFAULT_EXPENSES_FILE = "data/expenses.csv";
    public static final String DEFAULT_BUDGET_FILE = "data/budget.csv";

    private static final String EXPENSE_HEADER = "id,amount,category,description,date";
    private static final String BUDGET_HEADER = "item,amount";
    private static final String PAYCHECK_KEY = "Paycheck";

    private final Path expensesFile;
    private final Path budgetFile;
    private final List<String> warnings = new ArrayList<>();

    /** Uses data/expenses.csv and data/budget.csv inside the project folder. */
    public DataManager() {
        this(DEFAULT_EXPENSES_FILE, DEFAULT_BUDGET_FILE);
    }

    /** Uses custom file locations (useful for testing). */
    public DataManager(String expensesFilePath, String budgetFilePath) {
        this.expensesFile = Paths.get(expensesFilePath);
        this.budgetFile = Paths.get(budgetFilePath);
    }

    // ===================== EXPENSES =====================

    /** Loads all valid expenses. Returns an empty list if the file does not exist yet. */
    public List<Expense> loadExpenses() {
        List<Expense> expenses = new ArrayList<>();
        if (!Files.exists(expensesFile)) {
            return expenses;
        }
        Set<Integer> seenIds = new HashSet<>();
        for (String[] row : readDataRows(expensesFile, EXPENSE_HEADER)) {
            int lineNumber = Integer.parseInt(row[0]);
            try {
                Expense expense = parseExpense(row[1]);
                if (!seenIds.add(expense.getId())) {
                    warnings.add(expensesFile + " line " + lineNumber
                            + ": duplicate ID " + expense.getId() + " skipped.");
                    continue;
                }
                expenses.add(expense);
            } catch (IllegalArgumentException | DateTimeParseException e) {
                warnings.add(expensesFile + " line " + lineNumber + ": " + e.getMessage());
            }
        }
        return expenses;
    }

    /** Saves expenses, e.g. dataManager.saveExpenses(expenseController.viewExpenses()). */
    public void saveExpenses(Collection<Expense> expenses) {
        List<String> lines = new ArrayList<>();
        lines.add(EXPENSE_HEADER);
        for (Expense expense : expenses) {
            lines.add(String.join(",",
                    String.valueOf(expense.getId()),
                    formatMoney(expense.getAmount()),
                    escapeCsv(expense.getCategory()),
                    escapeCsv(expense.getDescription()),
                    expense.getDate().toString()));
        }
        writeLines(expensesFile, lines);
    }

    private Expense parseExpense(String line) {
        List<String> fields = parseCsvLine(line);
        if (fields.size() != 5) {
            throw new IllegalArgumentException("expected 5 columns but found " + fields.size() + ".");
        }
        int id = Integer.parseInt(fields.get(0).trim());
        double amount = Double.parseDouble(fields.get(1).trim());
        String category = WalletWatchCategories.normalize(fields.get(2));
        String description = fields.get(3).trim();
        LocalDate date = LocalDate.parse(fields.get(4).trim());

        if (id < 1) {
            throw new IllegalArgumentException("expense ID must be positive.");
        }
        if (!Double.isFinite(amount) || amount <= 0) {
            throw new IllegalArgumentException("expense amount must be greater than zero.");
        }
        if (description.isEmpty()) {
            throw new IllegalArgumentException("description cannot be blank.");
        }
        return new Expense(id, amount, category, description, date);
    }

    // ===================== BUDGET =====================

    /** Loads the budget. Returns an empty Budget (all zeros) if the file does not exist yet. */
    public Budget loadBudget() {
        Budget budget = new Budget();
        if (!Files.exists(budgetFile)) {
            return budget;
        }
        for (String[] row : readDataRows(budgetFile, BUDGET_HEADER)) {
            int lineNumber = Integer.parseInt(row[0]);
            try {
                List<String> fields = parseCsvLine(row[1]);
                if (fields.size() != 2) {
                    throw new IllegalArgumentException("expected 2 columns but found " + fields.size() + ".");
                }
                String item = fields.get(0).trim();
                double amount = Double.parseDouble(fields.get(1).trim());
                if (item.equalsIgnoreCase(PAYCHECK_KEY)) {
                    budget.setPaycheckAmount(amount);
                } else {
                    budget.setCategoryBudget(item, amount);
                }
            } catch (IllegalArgumentException e) {
                warnings.add(budgetFile + " line " + lineNumber + ": " + e.getMessage());
            }
        }
        return budget;
    }

    /** Saves the paycheck amount and every category limit. */
    public void saveBudget(Budget budget) {
        List<String> lines = new ArrayList<>();
        lines.add(BUDGET_HEADER);
        lines.add(PAYCHECK_KEY + "," + formatMoney(budget.getPaycheckAmount()));
        for (Map.Entry<String, Double> entry : budget.getCategoryBudgets().entrySet()) {
            lines.add(escapeCsv(entry.getKey()) + "," + formatMoney(entry.getValue()));
        }
        writeLines(budgetFile, lines);
    }

    // ===================== HELPERS =====================

    /** Problems found while loading (bad rows that were skipped). */
    public List<String> getWarnings() {
        return Collections.unmodifiableList(new ArrayList<>(warnings));
    }

    public Path getExpensesFile() {
        return expensesFile;
    }

    public Path getBudgetFile() {
        return budgetFile;
    }

    /** Reads non-blank lines after the header. Each result is {lineNumber, lineText}. */
    private List<String[]> readDataRows(Path file, String expectedHeader) {
        List<String[]> rows = new ArrayList<>();
        try (BufferedReader reader = Files.newBufferedReader(file, StandardCharsets.UTF_8)) {
            String line;
            int lineNumber = 0;
            while ((line = reader.readLine()) != null) {
                lineNumber++;
                if (lineNumber == 1) {
                    line = line.replace("\uFEFF", ""); // remove BOM added by Excel
                    if (line.trim().equalsIgnoreCase(expectedHeader)) {
                        continue;
                    }
                }
                if (!line.isBlank()) {
                    rows.add(new String[] {String.valueOf(lineNumber), line});
                }
            }
        } catch (IOException e) {
            throw new UncheckedIOException("Could not read " + file, e);
        }
        return rows;
    }

    /** Writes to a temporary file first so a crash does not corrupt the real file. */
    private void writeLines(Path file, List<String> lines) {
        try {
            Path parent = file.toAbsolutePath().getParent();
            if (parent != null) {
                Files.createDirectories(parent);
            }
            Path temp = file.resolveSibling(file.getFileName() + ".tmp");
            Files.write(temp, lines, StandardCharsets.UTF_8);
            Files.move(temp, file, StandardCopyOption.REPLACE_EXISTING);
        } catch (IOException e) {
            throw new UncheckedIOException("Could not save " + file, e);
        }
    }

    /** Always uses '.' as the decimal separator so commas never break the CSV. */
    private static String formatMoney(double amount) {
        return String.format(Locale.US, "%.2f", amount);
    }

    /** Wraps a value in quotes if it contains a comma, quote, or line break. */
    static String escapeCsv(String value) {
        if (value == null) {
            return "";
        }
        String clean = value.replace("\r", " ").replace("\n", " ");
        if (clean.contains(",") || clean.contains("\"")) {
            return "\"" + clean.replace("\"", "\"\"") + "\"";
        }
        return clean;
    }

    /** Splits one CSV line, supporting quoted fields such as "Pizza, wings". */
    static List<String> parseCsvLine(String line) {
        List<String> fields = new ArrayList<>();
        StringBuilder current = new StringBuilder();
        boolean inQuotes = false;
        for (int i = 0; i < line.length(); i++) {
            char c = line.charAt(i);
            if (inQuotes) {
                if (c == '"') {
                    if (i + 1 < line.length() && line.charAt(i + 1) == '"') {
                        current.append('"');
                        i++;
                    } else {
                        inQuotes = false;
                    }
                } else {
                    current.append(c);
                }
            } else if (c == '"') {
                inQuotes = true;
            } else if (c == ',') {
                fields.add(current.toString());
                current.setLength(0);
            } else {
                current.append(c);
            }
        }
        if (inQuotes) {
            throw new IllegalArgumentException("unclosed quote in line.");
        }
        fields.add(current.toString());
        return fields;
    }
}
