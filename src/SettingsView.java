
import javafx.scene.Node;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;

public final class SettingsView {
    private SettingsView() {}

    public static Node create(WalletWatchApp app) {

        // Page heading
        Label title = UiKit.title("Settings");
        Label subtitle = UiKit.muted(
                "Manage your budget and account information.");
        VBox header = new VBox(5, title, subtitle);

        // Monthly budget
        Label budgetTitle = UiKit.sectionTitle("Monthly budget");
        Label budgetInfo = UiKit.muted(
                "Set your income and spending limits.");

        TextField income = new TextField(
                format(app.budgets().getPaycheckAmount()));
        income.setPromptText("0.00");
        income.setPrefWidth(230);
        income.setMaxWidth(230);

        VBox incomeField = field("Monthly income ($)", income);

        Label limitsTitle = new Label("Spending limits");
        limitsTitle.getStyleClass().add("bold-label");

        // Category spending limits
        Map<String, TextField> inputs = new LinkedHashMap<>();
        HBox limitsRow = new HBox(15);

        for (String category : WalletWatchCategories.all()) {
            TextField input = new TextField(
                    format(app.budgets().getCategoryBudget(category)));
            input.setPromptText("0.00");
            input.setMaxWidth(Double.MAX_VALUE);
            inputs.put(category, input);

            VBox categoryField = field(category + " ($)", input);
            categoryField.setMaxWidth(Double.MAX_VALUE);
            HBox.setHgrow(categoryField, Priority.ALWAYS);
            limitsRow.getChildren().add(categoryField);
        }

        Label budgetError = errorLabel();
        Button saveBudget = UiKit.button("Save budget", "primary-button");

        saveBudget.setOnAction(e -> {
            budgetError.setText("");

            try {
                double monthly = money(income.getText());
                Map<String, Double> limits = new LinkedHashMap<>();

                for (Map.Entry<String, TextField> entry : inputs.entrySet()) {
                    limits.put(entry.getKey(),
                            money(entry.getValue().getText()));
                }

                app.updateBudget(monthly, limits);
                UiKit.showInfo("Saved",
                        "Your monthly budget has been updated.");

            } catch (RuntimeException ex) {
                budgetError.setText(ex.getMessage() == null
                        ? "Unable to save budget."
                        : ex.getMessage());
            }
        });

        VBox budget = new VBox(18,
                budgetTitle,
                budgetInfo,
                incomeField,
                limitsTitle,
                limitsRow,
                budgetError,
                saveBudget
        );

        budget.setMaxWidth(720);
        budget.getStyleClass().add("settings-budget");
        saveBudget.setMaxWidth(165);

        // Your profile
        Label profileTitle = UiKit.sectionTitle("Your profile");
        VBox profile = new VBox(14, profileTitle);
        profile.setMaxWidth(720);
        profile.getStyleClass().add("settings-profile");

        if (app.profiles().hasAccount()
                && !app.currentUser().email().isBlank()) {

            TextField name = new TextField(app.currentUser().name());
            TextField email = new TextField(app.currentUser().email());

            name.setMaxWidth(Double.MAX_VALUE);
            email.setMaxWidth(Double.MAX_VALUE);

            VBox nameField = field("Name", name);
            VBox emailField = field("Email address", email);

            HBox profileFields = new HBox(18, nameField, emailField);

            HBox.setHgrow(nameField, Priority.ALWAYS);
            HBox.setHgrow(emailField, Priority.ALWAYS);

            nameField.setMaxWidth(Double.MAX_VALUE);
            emailField.setMaxWidth(Double.MAX_VALUE);

            Label profileError = errorLabel();

            Button saveProfile = UiKit.button(
                    "Update profile", "secondary-button");

            saveProfile.setOnAction(e -> {
                profileError.setText("");

                try {
                    app.profiles().updateProfile(
                            name.getText(), email.getText());

                    app.signIn(app.profiles().profile());
                    app.open("settings");

                    UiKit.showInfo("Saved",
                            "Your profile has been updated.");

                } catch (RuntimeException ex) {
                    profileError.setText(ex.getMessage() == null
                            ? "Unable to update profile."
                            : ex.getMessage());
                }
            });

            profile.getChildren().addAll(
                    profileFields,
                    profileError,
                    saveProfile
            );

        } else {
            Label guestNote = UiKit.muted(
                    "You're using guest mode. Sign out to create an account.");
            guestNote.setWrapText(true);
            profile.getChildren().add(guestNote);
        }

        // Separate budget and profile sections
        Separator divider = new Separator();
        divider.setMaxWidth(720);

        return UiKit.page(
                header,
                budget,
                divider,
                profile
        );
    }

    private static VBox field(String label, TextField input) {
        Label caption = new Label(label);
        caption.getStyleClass().add("settings-field-label");
        return new VBox(7, caption, input);
    }

    private static Label errorLabel() {
        Label error = new Label();
        error.getStyleClass().add("form-error");
        error.setWrapText(true);

        error.visibleProperty().bind(
                error.textProperty().isNotEmpty());
        error.managedProperty().bind(
                error.visibleProperty());

        return error;
    }

    private static String format(double value) {
        return String.format(Locale.US, "%.2f", value);
    }

    private static double money(String raw) {
        try {
            double value = Double.parseDouble(
                    raw.trim().replace("$", ""));

            if (!Double.isFinite(value) || value < 0) {
                throw new NumberFormatException();
            }

            return value;

        } catch (NumberFormatException ex) {
            throw new IllegalArgumentException(
                    "Enter a valid nonnegative amount.");
        }
    }
}
