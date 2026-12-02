
import javafx.geometry.Insets;
import javafx.scene.Node;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;

import java.util.Locale;

public final class UiKit {
    private UiKit() {}

    public static String money(double amount) {
        return String.format(Locale.US, "$%,.2f", amount);
    }

    public static Label title(String value) {
        Label label = new Label(value);
        label.getStyleClass().add("page-title");
        return label;
    }

    public static Label muted(String value) {
        Label label = new Label(value);
        label.getStyleClass().add("muted");
        return label;
    }

    public static Label sectionTitle(String value) {
        Label label = new Label(value);
        label.getStyleClass().add("section-title");
        return label;
    }

    public static Label fieldLabel(String value) {
        Label label = new Label(value);
        label.getStyleClass().add("field-label");
        return label;
    }

    public static Button button(String text, String style) {
        Button button = new Button(text);
        button.getStyleClass().add(style);
        return button;
    }

    // Used for sections that need a background
    public static VBox panel(Node... nodes) {
        VBox box = new VBox(12, nodes);
        box.getStyleClass().add("panel");
        return box;
    }

    // Shared layout for application pages
    public static VBox page(Node... nodes) {
        VBox box = new VBox(26, nodes);
        box.getStyleClass().add("page");
        box.setFillWidth(true);
        box.setPadding(new Insets(28, 36, 36, 36));
        return box;
    }

    // Pushes elements to opposite sides of an HBox
    public static Region spacer() {
        Region region = new Region();
        HBox.setHgrow(region, Priority.ALWAYS);
        return region;
    }

    public static void showError(String title, String message) {
        Alert alert = new Alert(Alert.AlertType.ERROR);
        alert.setTitle(title);
        alert.setHeaderText(title);
        alert.setContentText(message);
        alert.showAndWait();
    }

    public static void showInfo(String title, String message) {
        Alert alert = new Alert(Alert.AlertType.INFORMATION);
        alert.setTitle(title);
        alert.setHeaderText(null);
        alert.setContentText(message);
        alert.showAndWait();
    }
}
