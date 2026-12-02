
import javafx.beans.property.*;
import javafx.collections.*;
import javafx.collections.transformation.*;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.*;
import javafx.scene.layout.*;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.Comparator;
import java.util.Locale;
import java.util.Optional;

public final class TransactionsView {
    private static final DateTimeFormatter DATE =
            DateTimeFormatter.ofPattern("MMM d, yyyy");

    private TransactionsView() {}

    public static Node create(WalletWatchApp app) {

        // Page header
        Label title = UiKit.title("Transactions");
        Label subtitle = UiKit.muted("Review and manage your recorded expenses.");

        Button add = UiKit.button("+ Add expense", "primary-button");
        add.setOnAction(e -> app.open("add"));

        HBox header = new HBox(15,
                new VBox(5, title, subtitle), UiKit.spacer(), add);
        header.setAlignment(Pos.CENTER_LEFT);

        // Search and category filters
        TextField search = new TextField();
        search.setPromptText("Search transactions...");
        search.setPrefWidth(310);

        ComboBox<String> category = new ComboBox<>();
        category.getItems().add("All categories");
        category.getItems().addAll(WalletWatchCategories.all());
        category.setValue("All categories");
        category.setPrefWidth(175);

        Button clear = UiKit.button("Clear filters", "text-button");
        clear.setOnAction(e -> {
            search.clear();
            category.setValue("All categories");
        });

        HBox filters = new HBox(12, search, category, clear);
        filters.setAlignment(Pos.CENTER_LEFT);
        filters.getStyleClass().add("transaction-filters");

        // Transaction data
        ObservableList<Expense> original =
                FXCollections.observableArrayList(app.expenses().viewExpenses());

        original.sort(Comparator.comparing(Expense::getDate).reversed()
                .thenComparing(Comparator.comparingInt(Expense::getId).reversed()));

        FilteredList<Expense> filtered = new FilteredList<>(original);

        Runnable applyFilter = () -> {
            String query = search.getText().trim().toLowerCase(Locale.ROOT);
            String selected = category.getValue();

            filtered.setPredicate(exp ->
                    (query.isEmpty()
                            || exp.getDescription().toLowerCase(Locale.ROOT).contains(query)
                            || exp.getCategory().toLowerCase(Locale.ROOT).contains(query))
                            && ("All categories".equals(selected)
                            || exp.getCategory().equals(selected)));
        };

        search.textProperty().addListener((obs, old, value) -> applyFilter.run());
        category.setOnAction(e -> applyFilter.run());

        // Table
        TableView<Expense> table = new TableView<>();
        table.getStyleClass().add("expense-table");
        table.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);
        table.setPlaceholder(UiKit.muted("No transactions found."));
        table.setPrefHeight(460);

        TableColumn<Expense, LocalDate> dateCol = new TableColumn<>("Date");
        dateCol.setCellValueFactory(c ->
                new ReadOnlyObjectWrapper<>(c.getValue().getDate()));
        dateCol.setCellFactory(c -> new TableCell<>() {
            @Override protected void updateItem(LocalDate value, boolean empty) {
                super.updateItem(value, empty);
                setText(empty || value == null ? null : DATE.format(value));
            }
        });
        dateCol.setPrefWidth(120);

        TableColumn<Expense, String> descCol = new TableColumn<>("Description");
        descCol.setCellValueFactory(c ->
                new SimpleStringProperty(c.getValue().getDescription()));
        descCol.setPrefWidth(260);

        TableColumn<Expense, String> catCol = new TableColumn<>("Category");
        catCol.setCellValueFactory(c ->
                new SimpleStringProperty(c.getValue().getCategory()));
        catCol.setPrefWidth(120);

        TableColumn<Expense, Number> amountCol = new TableColumn<>("Amount");
        amountCol.setCellValueFactory(c ->
                new ReadOnlyObjectWrapper<>(c.getValue().getAmount()));
        amountCol.setCellFactory(c -> new TableCell<>() {
            @Override protected void updateItem(Number value, boolean empty) {
                super.updateItem(value, empty);
                setText(empty || value == null ? null : UiKit.money(value.doubleValue()));
            }
        });
        amountCol.setPrefWidth(110);

        // Edit and delete actions
        TableColumn<Expense, Expense> actions = new TableColumn<>("Actions");
        actions.setPrefWidth(150);
        actions.setSortable(false);
        actions.setCellValueFactory(c ->
                new ReadOnlyObjectWrapper<>(c.getValue()));

        actions.setCellFactory(c -> new TableCell<>() {
            private final Button edit = UiKit.button("Edit", "table-action");
            private final Button delete = UiKit.button("Delete", "table-action-danger");
            private final HBox buttons = new HBox(8, edit, delete);

            {
                buttons.setAlignment(Pos.CENTER_LEFT);

                edit.setOnAction(e -> {
                    Expense exp = getItem();
                    if (exp != null) app.editExpense(exp);
                });

                delete.setOnAction(e -> {
                    Expense exp = getItem();
                    if (exp == null) return;

                    Alert confirm = new Alert(Alert.AlertType.CONFIRMATION);
                    confirm.setTitle("Delete transaction");
                    confirm.setHeaderText("Remove this expense?");
                    confirm.setContentText(
                            exp.getDescription() + " — " + UiKit.money(exp.getAmount()));

                    Optional<ButtonType> response = confirm.showAndWait();

                    if (response.isPresent() && response.get() == ButtonType.OK) {
                        try {
                            app.deleteExpense(exp.getId());
                        } catch (RuntimeException ex) {
                            UiKit.showError("Unable to delete", ex.getMessage());
                        }
                    }
                });
            }

            @Override protected void updateItem(Expense value, boolean empty) {
                super.updateItem(value, empty);
                setGraphic(empty || value == null ? null : buttons);
            }
        });

        table.getColumns().addAll(dateCol, descCol, catCol, amountCol, actions);

        SortedList<Expense> sorted = new SortedList<>(filtered);
        sorted.comparatorProperty().bind(table.comparatorProperty());
        table.setItems(sorted);

        dateCol.setSortType(TableColumn.SortType.DESCENDING);
        table.getSortOrder().add(dateCol);
        table.sort();

        // Transaction count
        Label count = UiKit.muted("");
        count.textProperty().bind(
                javafx.beans.binding.Bindings.size(filtered).asString("%d transactions"));

        Label note = UiKit.muted("Changes are saved automatically on this device.");

        HBox footer = new HBox(12, count, UiKit.spacer(), note);
        footer.setAlignment(Pos.CENTER_LEFT);

        // Final layout
        VBox history = new VBox(16, filters, table, footer);
        history.getStyleClass().add("transaction-history");
        history.setMaxWidth(Double.MAX_VALUE);
        VBox.setVgrow(table, Priority.ALWAYS);

        return UiKit.page(header, history);
    }
}
