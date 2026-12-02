
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

/** Valid spending categories shared by the expense and budget controllers. */
public final class WalletWatchCategories {
    public static final String FOOD = "Food";
    public static final String BILLS = "Bills";
    public static final String MISCELLANEOUS = "Miscellaneous";

    private static final List<String> ALL = Collections.unmodifiableList(
            Arrays.asList(FOOD, BILLS, MISCELLANEOUS));

    private WalletWatchCategories() {
        // Utility class: no instances.
    }

    public static List<String> all() {
        return ALL;
    }

    /** Accept case-insensitive category input and return the standard name. */
    public static String normalize(String category) {
        if (category == null) {
            throw new IllegalArgumentException("Category is required.");
        }
        for (String allowed : ALL) {
            if (allowed.equalsIgnoreCase(category.trim())) {
                return allowed;
            }
        }
        throw new IllegalArgumentException(
                "Invalid category. Use Food, Bills, or Miscellaneous.");
    }
}
