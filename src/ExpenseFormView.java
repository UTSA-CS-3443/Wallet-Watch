
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import java.time.LocalDate;
import java.util.Locale;

public final class ExpenseFormView {
    private ExpenseFormView() {}

    public static Node create(WalletWatchApp app, Expense existing, String backRoute) {
        boolean editing = existing != null;

        // Page heading
        Label title = UiKit.title(editing ? "Edit expense" : "New expense");
        Label intro = UiKit.muted(editing
                ? "Update the information for this transaction."
                : "Keep a record of where your money goes.");
        VBox header = new VBox(6, title, intro);

        // Amount
        TextField amount = new TextField();
        amount.setPromptText("0.00");
        amount.setPrefHeight(48);
        amount.setMaxWidth(Double.MAX_VALUE);
        amount.getStyleClass().add("expense-amount-input");

        // Category
        ComboBox<String> category = new ComboBox<>();
        category.getItems().setAll(WalletWatchCategories.all());
        category.setValue(WalletWatchCategories.FOOD);
        category.setMaxWidth(Double.MAX_VALUE);

        // Description
        TextField description = new TextField();
        description.setPromptText("e.g., Grocery shopping");
        description.setMaxWidth(Double.MAX_VALUE);

        // Date
        DatePicker date = new DatePicker(LocalDate.now());
        date.setMaxWidth(Double.MAX_VALUE);

        // Existing expense details
        if (editing) {
            amount.setText(String.format(Locale.US, "%.2f", existing.getAmount()));
            category.setValue(existing.getCategory());
            description.setText(existing.getDescription());
            date.setValue(existing.getDate());
        }

        // Error messages
        Label error = new Label();
        error.getStyleClass().add("form-error");
        error.setWrapText(true);
        error.visibleProperty().bind(error.textProperty().isNotEmpty());
        error.managedProperty().bind(error.visibleProperty());

        // Form fields
        VBox amountField = field("AMOUNT ($)", amount);
        VBox categoryField = field("CATEGORY", category);
        VBox dateField = field("DATE", date);
        VBox descriptionField = field("DESCRIPTION", description);

        HBox details = new HBox(18, categoryField, dateField);
        HBox.setHgrow(categoryField, Priority.ALWAYS);
        HBox.setHgrow(dateField, Priority.ALWAYS);
        categoryField.setMaxWidth(Double.MAX_VALUE);
        dateField.setMaxWidth(Double.MAX_VALUE);

        // Form actions
        Button save = UiKit.button(
                editing ? "Save changes" : "Add expense", "primary-button");
        Button cancel = UiKit.button("Cancel", "secondary-button");

        save.setPrefWidth(150);
        cancel.setOnAction(e -> app.open(backRoute));

        save.setOnAction(e -> {
            error.setText("");

            try {
                double parsed = Double.parseDouble(
                        amount.getText().trim().replace("$", ""));

                if (date.getValue() == null)
                    throw new IllegalArgumentException("Select an expense date.");

                if (editing) {
                    app.updateExpense(existing.getId(), parsed,
                            category.getValue(), description.getText(), date.getValue());
                } else {
                    app.addExpense(parsed, category.getValue(),
                            description.getText(), date.getValue());
                }

            } catch (NumberFormatException ex) {
                error.setText("Enter a valid amount, such as 12.50.");
            } catch (RuntimeException ex) {
                error.setText(ex.getMessage() == null
                        ? "Unable to save expense." : ex.getMessage());
            }
        });

        HBox actions = new HBox(12, cancel, save);
        actions.setAlignment(Pos.CENTER_RIGHT);
        actions.getStyleClass().add("expense-actions");

        // Final layout
        VBox form = new VBox(22,
                amountField,
                details,
                descriptionField,
                error,
                actions
        );

        form.setMaxWidth(640);
        form.getStyleClass().add("expense-form");

        return UiKit.page(header, form);
    }

    private static VBox field(String label, Node input) {
        VBox box = new VBox(8, UiKit.fieldLabel(label), input);
        box.setMaxWidth(Double.MAX_VALUE);
        return box;
    }
}
