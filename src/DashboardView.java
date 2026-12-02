
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.util.*;

public final class DashboardView {
    private static final DateTimeFormatter MONTH = DateTimeFormatter.ofPattern("MMMM yyyy");
    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("MMM d");

    private DashboardView() {}

    public static Node create(WalletWatchApp app) {
        YearMonth selected = app.selectedMonth();

        // Dashboard header
        Label title = UiKit.title("Dashboard");
        Label greeting = UiKit.muted("Your money at a glance.");

        ComboBox<YearMonth> monthPicker = new ComboBox<>();
        List<YearMonth> months = new ArrayList<>(app.availableMonths());
        if (!months.contains(selected)) months.add(selected);
        months.sort(Comparator.reverseOrder());
        monthPicker.getItems().setAll(months);
        monthPicker.setValue(selected);
        monthPicker.setConverter(new javafx.util.StringConverter<>() {
            @Override public String toString(YearMonth value) {
                return value == null ? "" : MONTH.format(value);
            }
            @Override public YearMonth fromString(String text) {
                return selected;
            }
        });
        monthPicker.setOnAction(e -> {
            if (monthPicker.getValue() != null && !monthPicker.getValue().equals(app.selectedMonth()))
                app.chooseMonth(monthPicker.getValue());
        });


        HBox heading = new HBox(
                15,
                new VBox(5, title, greeting),
                UiKit.spacer(),
                monthPicker
        );
        heading.setAlignment(Pos.CENTER_LEFT);

        heading.setAlignment(Pos.CENTER_LEFT);

        // Financial overview
        double income = app.budgets().getPaycheckAmount();
        double spent = app.expenses().getTotalSpentForMonth(selected);
        double remaining = income - spent;

        Label balanceTitle = new Label("ESTIMATED REMAINING");
        balanceTitle.getStyleClass().add("feature-kicker");

        Label balanceAmount = new Label(UiKit.money(remaining));
        balanceAmount.getStyleClass().add("feature-balance");
        if (remaining < 0) balanceAmount.getStyleClass().add("negative");

        VBox balance = new VBox(12, balanceTitle, balanceAmount,
                UiKit.muted("Income minus expenses this month"));
        balance.getStyleClass().add("balance-feature");
        balance.setMaxWidth(Double.MAX_VALUE);

        VBox monthly = new VBox(12,
                UiKit.sectionTitle("This month"),
                moneyRow("Income", income, false),
                moneyRow("Spent", spent, true));
        monthly.getStyleClass().add("monthly-activity");
        monthly.setPrefWidth(290);

        HBox overview = new HBox(22, balance, monthly);
        HBox.setHgrow(balance, Priority.ALWAYS);

        // Category budgets
        VBox budgetPanel = new VBox(14, UiKit.sectionTitle("Your budgets"));
        budgetPanel.getStyleClass().add("dashboard-section");

        for (String category : WalletWatchCategories.all()) {
            double limit = app.budgets().getCategoryBudget(category);
            double used = app.spentInMonth(selected, category);
            double left = limit - used;

            Label name = new Label(category);
            name.getStyleClass().add("bold-label");

            Label info = UiKit.muted(limit > 0
                    ? UiKit.money(used) + " / " + UiKit.money(limit)
                    : UiKit.money(used) + " spent");

            HBox line = new HBox(8, name, UiKit.spacer(), info);
            line.setAlignment(Pos.CENTER_LEFT);

            VBox categoryBox = new VBox(8, line);
            categoryBox.getStyleClass().add("budget-item");

            if (limit > 0) {
                ProgressBar progress = new ProgressBar(Math.min(1, used / limit));
                progress.setMaxWidth(Double.MAX_VALUE);
                progress.setPrefHeight(7);
                if (used > limit) progress.getStyleClass().add("over-budget");

                Label status = UiKit.muted(left < 0
                        ? UiKit.money(-left) + " over budget"
                        : UiKit.money(left) + " remaining");
                categoryBox.getChildren().addAll(progress, status);
            } else {
                categoryBox.getChildren().add(UiKit.muted("No budget limit set"));
            }
            budgetPanel.getChildren().add(categoryBox);
        }

        Button editBudget = UiKit.button("Edit budget limits", "text-button");
        editBudget.setOnAction(e -> app.open("settings"));
        budgetPanel.getChildren().add(editBudget);

        // Recent transactions
        VBox transactions = new VBox(14, UiKit.sectionTitle("Recent activity"));
        transactions.getStyleClass().add("dashboard-section");

        List<Expense> recent = app.expensesInMonth(selected);
        if (recent.isEmpty()) {
            Label emptyTitle = new Label("No transactions yet");
            emptyTitle.getStyleClass().add("empty-title");

            Label message = UiKit.muted("Your expenses will appear here once you add them.");
            message.setWrapText(true);

            Button first = UiKit.button("Record an expense", "secondary-button");
            first.setOnAction(e -> app.open("add"));

            VBox empty = new VBox(12, emptyTitle, message, first);
            empty.getStyleClass().add("dashboard-empty");
            transactions.getChildren().add(empty);
        } else {
            recent.stream().limit(5).forEach(exp ->
                    transactions.getChildren().add(transactionRow(exp)));

            Button all = UiKit.button("View all transactions", "text-button");
            all.setOnAction(e -> app.open("transactions"));
            transactions.getChildren().add(all);
        }

        HBox lower = new HBox(28, budgetPanel, transactions);
        HBox.setHgrow(budgetPanel, Priority.ALWAYS);
        HBox.setHgrow(transactions, Priority.ALWAYS);
        budgetPanel.setMaxWidth(Double.MAX_VALUE);
        transactions.setMaxWidth(Double.MAX_VALUE);

        return UiKit.page(heading, overview, lower);
    }

    private static HBox moneyRow(String label, double value, boolean expense) {
        Label name = new Label(label);
        name.getStyleClass().add("flow-caption");

        Label amount = new Label(UiKit.money(value));
        amount.getStyleClass().add("flow-value");
        if (expense) amount.getStyleClass().add("expense-value");

        HBox row = new HBox(12, name, UiKit.spacer(), amount);
        row.setAlignment(Pos.CENTER_LEFT);
        row.getStyleClass().add("monthly-flow-row");
        return row;
    }

    private static HBox transactionRow(Expense exp) {
        Label name = new Label(exp.getDescription());
        name.getStyleClass().add("bold-label");
        name.setWrapText(true);

        Label details = UiKit.muted(DATE.format(exp.getDate()) +
                "  ·  " + exp.getCategory());

        Label amount = new Label("−" + UiKit.money(exp.getAmount()));
        amount.getStyleClass().add("expense-value");

        HBox row = new HBox(12, new VBox(4, name, details),
                UiKit.spacer(), amount);
        row.setAlignment(Pos.CENTER_LEFT);
        row.getStyleClass().add("transaction-row");
        return row;
    }
}
