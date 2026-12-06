import java.awt.Component;
import java.awt.Container;
import java.awt.GraphicsEnvironment;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.HashSet;
import java.util.Set;
import javax.swing.JButton;
import javax.swing.JTabbedPane;
import javax.swing.SwingUtilities;

public class PersonalTrackerTests {
    public static void main(String[] args) throws Exception {
        testAmountValidation();
        testFinanceOperations();
        testNoSpendTracking();
        testStorage();
        testSwingNavigation();
        System.out.println("All Personal Tracker core tests passed.");
    }

    private static void testAmountValidation() throws Exception {
        Category category = new Category("Test", "", 100);
        expectInvalidAmount(0, category);
        expectInvalidAmount(-1, category);
        expectInvalidAmount(Double.NaN, category);
        expectInvalidAmount(Double.POSITIVE_INFINITY, category);
        expectIllegalArgument(() -> new Category("Bad", "", 0));
        expectIllegalArgument(() -> new Category("Bad", "", -10));
    }

    private static void expectInvalidAmount(double amount, Category category) throws Exception {
        try {
            new ExpenseTransaction(amount, LocalDate.now(), "Validation", category,
                    SpendingReflection.NECESSARY);
            throw new AssertionError("Invalid transaction amount was accepted: " + amount);
        } catch (InvalidAmountException expected) {
            check(expected.getMessage() != null, "Custom exception should describe the error.");
        }
    }

    private static void testFinanceOperations() throws Exception {
        PersonalTrackerService service = new PersonalTrackerService(new TrackerData());
        service.updateProfile("local-user", "Test User", "test@example.com");
        Category food = service.addCategory("Food", "Groceries", 300);
        expectIllegalArgument(() -> service.addCategory("FOOD", "Duplicate", 100));
        service.updateCategory(food.getId(), "Meals", "Groceries and meals", 400);
        check("Meals".equals(food.getCategoryName()), "Category update should be applied.");
        Category unused = service.addCategory("Unused", "", 25);
        service.deleteCategory(unused.getId());
        check(service.getCategories().size() == 1, "Unused category should be deletable.");

        YearMonth month = YearMonth.now();
        Transaction income = service.saveTransaction(null, "Income", 1000,
                month.atDay(1), "Pay", null, null);
        Transaction expense = service.saveTransaction(null, "Expense", 120,
                month.atDay(2), "Groceries", food.getId(), SpendingReflection.NECESSARY);
        service.saveTransaction(null, "Expense", 30, month.atDay(3),
                "Coffee", food.getId(), SpendingReflection.OPTIONAL);
        check("Income".equals(income.getTransactionType()), "Income override should be used.");
        check("Expense".equals(expense.getTransactionType()), "Expense override should be used.");

        MonthlySummary summary = service.getMonthlySummary(month);
        close(summary.getTotalIncome(), 1000, "Monthly income");
        close(summary.getTotalExpenses(), 150, "Actual transaction expenses");
        close(summary.getRemainingBalance(), 850, "Remaining balance");
        close(summary.getExpensesForCategory(food), 150, "Category expenses");
        close(summary.getExpensesForReflection(SpendingReflection.NECESSARY), 120,
                "Necessary spending");
        close(summary.getExpensesForReflection(SpendingReflection.OPTIONAL), 30,
                "Optional spending");
        check(service.getSuggestedWeeklyAllowance(month) >= 0,
                "Weekly allowance should not be negative.");
        expectIllegalArgument(() -> service.deleteCategory(food.getId()));

        service.saveTransaction(expense.getId(), "Expense", 200, month.atDay(2),
                "Updated groceries", food.getId(), SpendingReflection.NECESSARY);
        close(service.getMonthlySummary(month).getTotalExpenses(), 230,
                "Edited transaction should update summary");
        service.deleteTransaction(expense.getId());
        close(service.getMonthlySummary(month).getTotalExpenses(), 30,
                "Deleted transaction should leave the summary");
    }

    private static void testNoSpendTracking() throws Exception {
        PersonalTrackerService service = new PersonalTrackerService(new TrackerData());
        LocalDate day = LocalDate.now().minusDays(1);
        service.recordNoSpendDay(day);
        check(service.getNoSpendDays(YearMonth.from(day)).size() == 1,
                "No-spend date should be recorded.");
        expectIllegalArgument(() -> service.recordNoSpendDay(LocalDate.now().plusDays(1)));
        service.removeNoSpendDay(day);
        check(service.getNoSpendDays(YearMonth.from(day)).isEmpty(),
                "A recorded no-spend date should be removable.");
        service.recordNoSpendDay(day);
        Category category = service.addCategory("Other", "", 100);
        service.saveTransaction(null, "Expense", 5, day, "Purchase",
                category.getId(), SpendingReflection.IMPULSE);
        check(service.getNoSpendDays(YearMonth.from(day)).isEmpty(),
                "Recording an expense should clear that no-spend date.");
    }

    private static void testStorage() throws Exception {
        Path directory = Files.createTempDirectory("personal-tracker-test");
        Path file = directory.resolve("tracker-data.ser");
        try {
            TrackerData data = new TrackerData();
            data.getUser().updateProfile("Stored User", "stored@example.com");
            Category category = new Category("Saved", "", 50);
            data.addCategory(category);
            data.getAccount().addTransaction(new IncomeTransaction(
                    500, LocalDate.now(), "Saved income"));
            data.addNoSpendDay(LocalDate.now().minusDays(1));
            TrackerStorage storage = new TrackerStorage(file);
            storage.save(data);
            TrackerData loaded = storage.load();
            check("Stored User".equals(loaded.getUser().getName()),
                    "Profile should survive saving and loading.");
            check(loaded.getCategories().size() == 1, "Categories should survive persistence.");
            check(loaded.getAccount().getTransactions().size() == 1,
                    "Transactions should survive persistence.");
            check(loaded.getNoSpendDays().size() == 1,
                    "No-spend dates should survive persistence.");
        } finally {
            Files.deleteIfExists(file);
            Files.deleteIfExists(directory);
        }
    }

    private static void testSwingNavigation() throws Exception {
        if (GraphicsEnvironment.isHeadless()) {
            System.out.println("GUI navigation smoke test skipped: environment is headless.");
            return;
        }
        SwingUtilities.invokeAndWait(() -> {
            PersonalTrackerFrame frame = new PersonalTrackerFrame(
                    new PersonalTrackerService(new TrackerData()),
                    new TrackerStorage(java.nio.file.Paths.get(
                            System.getProperty("java.io.tmpdir"), "tracker-ui-test.ser")));
            JTabbedPane tabs = (JTabbedPane) frame.getContentPane().getComponent(0);
            String[] expectedTabs = {
                "Dashboard", "Transactions", "Categories",
                "No-Spend Days", "Spending Reflection", "Profile"
            };
            check(tabs.getTabCount() == expectedTabs.length, "All GUI tabs should be present.");
            for (int i = 0; i < expectedTabs.length; i++) {
                check(expectedTabs[i].equals(tabs.getTitleAt(i)), "GUI tab title mismatch.");
                tabs.setSelectedIndex(i);
                check(tabs.getSelectedIndex() == i, "GUI tab navigation should work.");
            }
            Set<String> buttons = new HashSet<>();
            collectButtons(frame.getContentPane(), buttons);
            check(buttons.contains("Add Transaction"), "Transaction entry button is present.");
            check(buttons.contains("Edit Selected"), "Edit action button is present.");
            check(buttons.contains("Delete Selected"), "Delete action button is present.");
            check(buttons.contains("Record No-Spend Day"), "No-spend action button is present.");
            frame.dispose();
        });
    }

    private static void collectButtons(Container parent, Set<String> labels) {
        for (Component component : parent.getComponents()) {
            if (component instanceof JButton) {
                labels.add(((JButton) component).getText());
            }
            if (component instanceof Container) {
                collectButtons((Container) component, labels);
            }
        }
    }

    private static void expectIllegalArgument(Runnable action) {
        try {
            action.run();
            throw new AssertionError("Expected invalid input to be rejected.");
        } catch (IllegalArgumentException expected) {
            check(expected.getMessage() != null, "Validation error should have a message.");
        }
    }

    private static void close(double actual, double expected, String label) {
        check(Math.abs(actual - expected) < 0.001,
                label + " expected " + expected + " but was " + actual);
    }

    private static void check(boolean condition, String message) {
        if (!condition) {
            throw new AssertionError(message);
        }
    }
}
