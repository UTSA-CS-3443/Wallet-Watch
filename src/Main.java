
import java.util.Scanner;

/**
 * Starts WalletWatch and connects the controllers.
 */
public class Main {
    public static void main(String[] args) {
        DataManager dataManager = new DataManager();

        Budget budget = dataManager.loadBudget();

        ExpenseController expenses =
                new ExpenseController(dataManager.loadExpenses());

        BudgetController budgets =
                new BudgetController(budget, expenses);

        ConsoleUI console =
                new ConsoleUI(new Scanner(System.in), expenses, budgets);

        try {
            console.start();
        } finally {
            dataManager.saveExpenses(expenses.viewExpenses());
            dataManager.saveBudget(budget);
        }
    }
}