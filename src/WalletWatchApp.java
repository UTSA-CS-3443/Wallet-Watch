import javafx.application.Application;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.Priority;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;

import javafx.scene.layout.Region;

import java.time.LocalDate;
import java.time.YearMonth;
import java.util.Comparator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** The JavaFX entry point. The original console Main.java is still available. */
public class WalletWatchApp extends Application {
    private Stage stage;
    private StackPane root;
    private BorderPane shell;
    private VBox sidebar;
    private ScrollPane contentArea;
    private Label sidebarUser;
    private DataManager dataManager;
    private Budget budget;
    private ExpenseController expenses;
    private BudgetController budgets;
    private ProfileStore profileStore;
    private ProfileStore.Profile signedIn;
    private YearMonth selectedMonth;
    private String currentScreen = "dashboard";

    @Override
    public void start(Stage stage) {
        this.stage = stage;
        this.dataManager = new DataManager();
        this.budget = dataManager.loadBudget();
        this.expenses = new ExpenseController(dataManager.loadExpenses());
        this.budgets = new BudgetController(budget, expenses);
        try {
            java.nio.file.Files.deleteIfExists(
                    java.nio.file.Path.of("data", "profile.properties")
            );
        } catch (java.io.IOException e) {
            throw new IllegalStateException(
                    "Could not reset the account.", e
            );
        }

        this.profileStore = new ProfileStore();

        this.selectedMonth = chooseStartingMonth();

        root = new StackPane();
        Scene scene = new Scene(root, 1120, 750);
        java.net.URL css = getClass().getResource("/styles.css");

        System.out.println("CSS location: " + css);

        if (css != null) {
            scene.getStylesheets().add(css.toExternalForm());
        } else {
            System.out.println("CSS FILE NOT FOUND");
        }
        stage.setScene(scene);
        stage.setTitle("WalletWatch | Budget Tracker");
        stage.setMinWidth(900);
        stage.setMinHeight(600);
        stage.setOnCloseRequest(event -> {
            try {
                dataManager.saveExpenses(expenses.viewExpenses());
                dataManager.saveBudget(budget);
            } catch (RuntimeException ex) {
                event.consume();
                UiKit.showError("Unable to save", ex.getMessage());
            }
        });

        showAuth(!profileStore.hasAccount());
        stage.show();
    }

    private YearMonth chooseStartingMonth() {
        YearMonth latest = expenses.viewExpenses().stream()
                .map(exp -> YearMonth.from(exp.getDate()))
                .max(Comparator.naturalOrder())
                .orElse(null);
        YearMonth now = YearMonth.now();
        // Sample transactions from October should be visible in a November demonstration.
        if (latest != null && expenses.getTotalSpentForMonth(now) == 0) {
            return latest;
        }
        return now;
    }

    public Set<YearMonth> availableMonths() {
        Set<YearMonth> months = new LinkedHashSet<>();
        for (Expense expense : expenses.viewExpenses()) {
            months.add(YearMonth.from(expense.getDate()));
        }
        months.add(YearMonth.now());
        return months;
    }

    public void showAuth(boolean createAccount) {
        shell = null;
        root.getChildren().setAll(AuthView.create(this, createAccount));
    }


    public void signIn(ProfileStore.Profile profile) {
        loadSavedData();
        signedIn = profile;
        open("dashboard");
    }



    public void useDemo() {
        dataManager = new DataManager(
                "data/guest-expenses.csv",
                "data/guest-budget.csv"
        );

        budget = new Budget();
        expenses = new ExpenseController();
        budgets = new BudgetController(budget, expenses);

        selectedMonth = YearMonth.now();

        signedIn = new ProfileStore.Profile(
                "Guest",
                ""
        );

        open("dashboard");
    }



    public void logOut() {
        signedIn = null;
        loadSavedData();
        showAuth(!profileStore.hasAccount());
    }


    public void open(String screen) {
        if (shell == null) buildShell();
        currentScreen = screen;
        switch (screen) {
            case "dashboard" -> showPage(DashboardView.create(this));
            case "transactions" -> showPage(TransactionsView.create(this));
            case "savings" -> showPage(SavingsView.create(this));
            case "settings" -> showPage(SettingsView.create(this));
            case "add" -> showPage(ExpenseFormView.create(this, null, "dashboard"));
            default -> showPage(DashboardView.create(this));
        }
        refreshSidebar();
    }

    public void editExpense(Expense expense) {
        currentScreen = "transactions";
        showPage(ExpenseFormView.create(this, expense, "transactions"));
        refreshSidebar();
    }

    private void showPage(Node node) {
        contentArea.setContent(node);
        contentArea.setVvalue(0);
    }


    private void buildShell() {
        shell = new BorderPane();
        shell.getStyleClass().add("app-shell");

        sidebar = new VBox(10);
        sidebar.getStyleClass().add("sidebar");
        sidebar.setPrefWidth(205);
        sidebar.setMinWidth(205);

        contentArea = new ScrollPane();
        contentArea.getStyleClass().add("main-scroll");
        contentArea.setFitToWidth(true);
        contentArea.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        contentArea.setVbarPolicy(ScrollPane.ScrollBarPolicy.AS_NEEDED);

        shell.setLeft(sidebar);
        shell.setCenter(contentArea);

        root.getChildren().setAll(shell);
    }



    private void refreshSidebar() {
        sidebar.getChildren().clear();

        // App branding
        Label logo = new Label("WalletWatch");
        logo.getStyleClass().add("brand");

        VBox brand = new VBox(logo);
        brand.getStyleClass().add("brand-area");

        // Main action
        Button addExpense = UiKit.button("+ Add expense", "primary-button");
        addExpense.getStyleClass().add("sidebar-add");
        addExpense.setMaxWidth(Double.MAX_VALUE);
        addExpense.setOnAction(e -> open("add"));

        // Main navigation
        VBox navigation = new VBox(4,
                navButton("Dashboard", "dashboard"),
                navButton("Transactions", "transactions"),
                navButton("Savings", "savings")
        );

        // Push account options to the bottom
        Region filler = new Region();
        VBox.setVgrow(filler, Priority.ALWAYS);

        Button settings = navButton("Settings", "settings");

        sidebarUser = new Label(
                signedIn == null ? "" : signedIn.name()
        );
        sidebarUser.getStyleClass().add("sidebar-user");

        Button signOut = UiKit.button("Sign out", "sidebar-signout");
        signOut.setMaxWidth(Double.MAX_VALUE);
        signOut.setOnAction(e -> logOut());

        sidebar.getChildren().addAll(
                brand,
                addExpense,
                navigation,
                filler,
                settings,
                sidebarUser,
                signOut
        );
    }


    private Button navButton(String label, String route) {
        Button button = UiKit.button(label, "nav-button");
        button.setMaxWidth(Double.MAX_VALUE);
        if (currentScreen.equals(route)) {
            button.getStyleClass().add("nav-active");
        }
        button.setOnAction(event -> open(route));
        return button;
    }

    public void addExpense(double amount, String category, String description, LocalDate date) {
        expenses.addExpense(amount, category, description, date);
        dataManager.saveExpenses(expenses.viewExpenses());
        selectedMonth = YearMonth.from(date);
        open("transactions");
    }

    public void updateExpense(int id, double amount, String category, String description, LocalDate date) {
        if (!expenses.updateExpense(id, amount, category, description, date)) {
            throw new IllegalArgumentException("Expense was not found.");
        }
        dataManager.saveExpenses(expenses.viewExpenses());
        selectedMonth = YearMonth.from(date);
        open("transactions");
    }

    public void deleteExpense(int id) {
        if (!expenses.deleteExpense(id)) {
            throw new IllegalArgumentException("Expense was not found.");
        }
        dataManager.saveExpenses(expenses.viewExpenses());
        open("transactions");
    }

    public void updateBudget(double monthlyIncome, Map<String, Double> limits) {
        budgets.updatePaycheckAmount(monthlyIncome);
        for (Map.Entry<String, Double> entry : limits.entrySet()) {
            budgets.updateCategoryBudget(entry.getKey(), entry.getValue());
        }
        dataManager.saveBudget(budget);
        open("settings");
    }

    public double spentInMonth(YearMonth month, String category) {
        return expenses.viewExpenses().stream()
                .filter(exp -> YearMonth.from(exp.getDate()).equals(month))
                .filter(exp -> category.equals(exp.getCategory()))
                .mapToDouble(Expense::getAmount)
                .sum();
    }

    public List<Expense> expensesInMonth(YearMonth month) {
        return expenses.viewExpenses().stream()
                .filter(exp -> YearMonth.from(exp.getDate()).equals(month))
                .sorted(Comparator.comparing(Expense::getDate).reversed()
                        .thenComparing(Comparator.comparingInt(Expense::getId).reversed()))
                .toList();
    }

    public void chooseMonth(YearMonth month) {
        selectedMonth = month;
        open("dashboard");
    }

    public ProfileStore profiles() { return profileStore; }
    public ProfileStore.Profile currentUser() { return signedIn; }
    public YearMonth selectedMonth() { return selectedMonth; }
    public ExpenseController expenses() { return expenses; }
    public BudgetController budgets() { return budgets; }
    public Budget budget() { return budget; }

    private void loadSavedData() {
        dataManager = new DataManager();

        budget = dataManager.loadBudget();
        expenses = new ExpenseController(
                dataManager.loadExpenses()
        );
        budgets = new BudgetController(budget, expenses);

        selectedMonth = chooseStartingMonth();
    }

    private void clearFinancialData() {
        dataManager = new DataManager();

        budget = new Budget();
        expenses = new ExpenseController();
        budgets = new BudgetController(budget, expenses);

        dataManager.saveBudget(budget);
        dataManager.saveExpenses(expenses.viewExpenses());

        selectedMonth = YearMonth.now();
    }

    public void registerAccount(
            String name,
            String email,
            char[] password) {

        profileStore.createAccount(name, email, password);

        // Every newly created account starts empty.
        clearFinancialData();

        signIn(profileStore.profile());
    }

    public void startOver() {
        javafx.scene.control.Alert confirmation =
                new javafx.scene.control.Alert(
                        javafx.scene.control.Alert.AlertType.CONFIRMATION
                );

        confirmation.setTitle("Start New Account");
        confirmation.setHeaderText(
                "Reset WalletWatch?"
        );
        confirmation.setContentText(
                "This will delete your current account, " +
                        "budget, and transaction history. " +
                        "This cannot be undone."
        );

        var result = confirmation.showAndWait();

        if (result.isPresent() &&
                result.get() ==
                        javafx.scene.control.ButtonType.OK) {

            try {
                profileStore.clearAccount();
                clearFinancialData();

                signedIn = null;
                showAuth(true);
            } catch (RuntimeException ex) {
                UiKit.showError(
                        "Reset failed", ex.getMessage()
                );
            }
        }
    }

    @Override
    public void stop() {
        // Closing the desktop window also saves in-memory changes.
        dataManager.saveExpenses(expenses.viewExpenses());
        dataManager.saveBudget(budget);
    }

    public static void main(String[] args) {
        launch(args);
    }
}
