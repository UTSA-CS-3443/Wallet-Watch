import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.chart.CategoryAxis;
import javafx.scene.chart.LineChart;
import javafx.scene.chart.NumberAxis;
import javafx.scene.chart.XYChart;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;

import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/** Savings estimates use the existing backend's monthly income-minus-spending formula. */
public final class SavingsView {
    private static final DateTimeFormatter MONTH = DateTimeFormatter.ofPattern("MMM yyyy");
    private SavingsView() { }

    private record SavingMonth(YearMonth month, double income, double spent, double estimate) { }

    public static Node create(WalletWatchApp app) {
        Label title = UiKit.title("Savings estimate");
        Label subtitle = UiKit.muted("An estimate of what remains from your income after expenses.");
        List<SavingMonth> rows = new ArrayList<>();
        Map<YearMonth, Double> estimates = app.budgets().getMonthlySavingsEstimates();
        for (Map.Entry<YearMonth, Double> entry : estimates.entrySet()) {
            YearMonth month = entry.getKey();
            rows.add(new SavingMonth(month, app.budgets().getPaycheckAmount(),
                    app.expenses().getTotalSpentForMonth(month), entry.getValue()));
        }

        double total = rows.stream().mapToDouble(SavingMonth::estimate).sum();
        double average = rows.isEmpty() ? 0 : total / rows.size();
        double recent = rows.isEmpty() ? 0 : rows.get(rows.size() - 1).estimate();
        HBox totals = new HBox(14,
                summary("Estimated total", total),
                summary("Monthly average", average),
                summary("Latest recorded month", recent));
        totals.getChildren().forEach(n -> HBox.setHgrow(n, Priority.ALWAYS));

        Label explanation = new Label("How this works: monthly savings estimate = monthly income − expenses recorded in that month. " +
                "Only months containing expenses appear below. These numbers are not a bank balance or confirmed deposits.");
        explanation.setWrapText(true);
        explanation.getStyleClass().add("explanation");

        VBox history = UiKit.panel(UiKit.sectionTitle("Monthly breakdown"));
        if (rows.isEmpty()) {
            history.getChildren().add(UiKit.muted("No expenses recorded yet. Add an expense to see a monthly estimate."));
        } else {
            LineChart<String, Number> chart = new LineChart<>(new CategoryAxis(), new NumberAxis());
            chart.setAnimated(false);
            chart.setLegendVisible(false);
            chart.setCreateSymbols(true);
            chart.setPrefHeight(220);
            chart.getStyleClass().add("savings-chart");
            XYChart.Series<String, Number> line = new XYChart.Series<>();
            for (SavingMonth item : rows) {
                line.getData().add(new XYChart.Data<>(MONTH.format(item.month()), item.estimate()));
            }
            chart.getData().add(line);
            history.getChildren().add(chart);

            TableView<SavingMonth> table = new TableView<>();
            table.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);
            table.setPlaceholder(UiKit.muted("No monthly estimates."));
            TableColumn<SavingMonth, String> month = new TableColumn<>("Month");
            month.setCellValueFactory(d -> new SimpleStringProperty(MONTH.format(d.getValue().month())));
            TableColumn<SavingMonth, String> income = new TableColumn<>("Income");
            income.setCellValueFactory(d -> new SimpleStringProperty(UiKit.money(d.getValue().income())));
            TableColumn<SavingMonth, String> spent = new TableColumn<>("Expenses");
            spent.setCellValueFactory(d -> new SimpleStringProperty(UiKit.money(d.getValue().spent())));
            TableColumn<SavingMonth, String> estimate = new TableColumn<>("Estimate");
            estimate.setCellValueFactory(d -> new SimpleStringProperty(UiKit.money(d.getValue().estimate())));
            table.getColumns().addAll(month, income, spent, estimate);
            List<SavingMonth> newestFirst = new ArrayList<>(rows);
            java.util.Collections.reverse(newestFirst);
            table.setItems(FXCollections.observableArrayList(newestFirst));
            table.setPrefHeight(Math.min(400, 55 + rows.size() * 34));
            history.getChildren().add(table);
        }
        return UiKit.page(new VBox(5, title, subtitle), totals, explanation, history);
    }

    private static VBox summary(String name, double value) {
        Label figure = new Label(UiKit.money(value));
        figure.getStyleClass().add("stat-number");
        if (value < 0) figure.getStyleClass().add("negative");
        VBox box = UiKit.panel(UiKit.muted(name), figure);
        box.setMaxWidth(Double.MAX_VALUE);
        box.getStyleClass().add("stat-card");
        return box;
    }
}
