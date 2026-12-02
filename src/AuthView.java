
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import java.util.Arrays;

public final class AuthView {
    private AuthView() {}

    public static Node create(WalletWatchApp app, boolean signup) {

        // Left side: branding
        Label brand = new Label("WalletWatch");
        brand.getStyleClass().add("auth-brand");

        Label tagline = new Label("Always keep track.");
        tagline.getStyleClass().add("auth-tagline");

        Label description = new Label(
                "Track your spending, manage your budget, " +
                        "Truly see where your money goes."
        );
        description.setWrapText(true);
        description.getStyleClass().add("auth-description");

        Region divider = new Region();
        divider.getStyleClass().add("auth-accent");

        VBox intro = new VBox(18, brand, divider, tagline, description);
        intro.getStyleClass().add("auth-intro");
        intro.setPrefWidth(240);
        intro.setMinWidth(240);

        // Right side: account form
        Label heading = new Label(signup ? "Create an account" : "Welcome back");
        heading.getStyleClass().add("auth-heading");

        Label subtitle = UiKit.muted(signup
                ? "Set up your account to get started."
                : "Sign in to continue tracking your expenses.");

        TextField name = new TextField();
        name.setPromptText("Your name");

        TextField email = new TextField();
        email.setPromptText("you@example.com");

        PasswordField password = new PasswordField();
        password.setPromptText("Enter password");

        PasswordField confirmation = new PasswordField();
        confirmation.setPromptText("Re-enter password");

        VBox fields = new VBox(12);
        if (signup) fields.getChildren().add(field("Full name", name));
        fields.getChildren().addAll(
                field("Email address", email),
                field("Password", password)
        );
        if (signup) fields.getChildren().add(field("Confirm password", confirmation));

        Label error = new Label();
        error.getStyleClass().add("form-error");
        error.setWrapText(true);
        error.setVisible(false);
        error.managedProperty().bind(error.visibleProperty());

        Button submit = UiKit.button(
                signup ? "Create account" : "Sign in", "primary-button");
        submit.setMaxWidth(Double.MAX_VALUE);

        submit.setOnAction(event -> {
            error.setText("");
            error.setVisible(false);
            char[] pass = password.getText().toCharArray();

            try {
                if (signup) {
                    if (!password.getText().equals(confirmation.getText())) {
                        throw new IllegalArgumentException("Passwords do not match.");
                    }
                    app.registerAccount(name.getText(), email.getText(), pass);
                } else if (app.profiles().authenticate(email.getText(), pass)) {
                    app.signIn(app.profiles().profile());
                } else {
                    error.setText("Incorrect email or password.");
                    error.setVisible(true);
                }
            } catch (RuntimeException ex) {
                error.setText(ex.getMessage() == null
                        ? "Something went wrong. Please try again."
                        : ex.getMessage());
                error.setVisible(true);
            } finally {
                Arrays.fill(pass, '\0');
            }
        });

        password.setOnAction(e -> submit.fire());
        confirmation.setOnAction(e -> submit.fire());

        Button switchMode = UiKit.button(
                signup ? "Already have an account? Sign in"
                        : "Don't have an account? Sign up",
                "text-button"
        );

        switchMode.setOnAction(e -> app.showAuth(!signup));

        if (!signup && app.profiles().hasAccount()) {
            switchMode.setVisible(false);
            switchMode.setManaged(false);
        }

        Button guest = UiKit.button("Continue as guest", "secondary-button");
        guest.setMaxWidth(Double.MAX_VALUE);
        guest.setOnAction(e -> app.useDemo());

        Label footnote = UiKit.muted(
                "Your account is stored locally. No email is sent."
        );
        footnote.setWrapText(true);

        VBox form = new VBox(14,
                heading, subtitle, fields, error,
                submit, switchMode, guest, footnote
        );
        form.getStyleClass().add("auth-form");
        form.setPrefWidth(360);
        form.setMaxWidth(360);

        HBox content = new HBox(55, intro, form);
        content.setAlignment(Pos.CENTER);
        content.getStyleClass().add("auth-layout");

        StackPane screen = new StackPane(content);
        screen.getStyleClass().add("auth-screen");
        screen.setMinHeight(610);

        ScrollPane scroll = new ScrollPane(screen);
        scroll.setFitToWidth(true);
        scroll.setFitToHeight(true);
        scroll.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        scroll.getStyleClass().add("auth-scroll");

        return scroll;
    }

    private static VBox field(String label, TextField input) {
        Label caption = UiKit.fieldLabel(label);
        input.setMaxWidth(Double.MAX_VALUE);
        return new VBox(6, caption, input);
    }
}
