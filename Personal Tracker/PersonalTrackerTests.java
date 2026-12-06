import java.awt.Component;
import java.awt.Container;
import java.awt.GraphicsEnvironment;
import java.awt.Color;
import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.HashSet;
import java.util.Scanner;
import java.util.Set;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JTabbedPane;
import javax.swing.JTable;
import javax.swing.SwingUtilities;
import javax.swing.UIManager;
import javax.swing.border.CompoundBorder;
import javax.swing.border.MatteBorder;

public class PersonalTrackerTests {
    public static void main(String[] args) throws Exception {
        testAmountValidation();
        testFinanceOperations();
        testNoSpendTracking();
        testInMemoryData();
        testConsoleWorkflow();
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

    private static void testInMemoryData() {
        TrackerData firstRun = new TrackerData();
        PersonalTrackerService firstService = new PersonalTrackerService(firstRun);
        firstService.updateProfile("local-user", "Temporary User", "");
        firstService.addCategory("Temporary", "", 25);

        TrackerData nextRun = new TrackerData();
        check("Personal Tracker User".equals(nextRun.getUser().getName()),
                "A new application run should have a fresh profile.");
        check(nextRun.getCategories().isEmpty(),
                "A new application run should have no previous categories.");
        check(nextRun.getAccount().getTransactions().isEmpty(),
                "A new application run should have no previous transactions.");
        check(nextRun.getNoSpendDays().isEmpty(),
                "A new application run should have no previous no-spend dates.");
    }

    private static void testConsoleWorkflow() throws Exception {
        PersonalTrackerService incomeService = new PersonalTrackerService(new TrackerData());
        String incomeInput = "8\nabc\n0\n12.50\n"
                + LocalDate.now() + "\nPart-time work\n0\n";
        ByteArrayOutputStream incomeOutput = new ByteArrayOutputStream();
        PersonalTrackerConsole incomeConsole = new PersonalTrackerConsole(
                incomeService, new Scanner(incomeInput),
                new PrintStream(incomeOutput, true, "UTF-8"));
        incomeConsole.run();
        check(incomeService.getTransactions().size() == 1,
                "Console should record income after invalid amounts are corrected.");
        close(incomeService.getTransactions().get(0).getAmount(), 12.50,
                "Console income amount");
        check(incomeOutput.toString("UTF-8").contains("Enter a valid number."),
                "Console should explain non-numeric amount input.");
        check(incomeOutput.toString("UTF-8").contains("Enter a number greater than zero."),
                "Console should reject zero amounts.");

        PersonalTrackerService expenseService = new PersonalTrackerService(new TrackerData());
        Category category = expenseService.addCategory("Food", "", 100);
        String expenseInput = "9\n-5\n20.25\n" + LocalDate.now()
                + "\nLunch\n1\n3\n0\n";
        ByteArrayOutputStream expenseOutput = new ByteArrayOutputStream();
        PersonalTrackerConsole expenseConsole = new PersonalTrackerConsole(
                expenseService, new Scanner(expenseInput),
                new PrintStream(expenseOutput, true, "UTF-8"));
        expenseConsole.run();
        check(expenseService.getTransactions().size() == 1,
                "Console should record an expense after a negative amount is corrected.");
        Transaction transaction = expenseService.getTransactions().get(0);
        check(transaction instanceof ExpenseTransaction,
                "Console expense workflow should create an expense subtype.");
        check(category.equals(transaction.getCategory()),
                "Console expense workflow should assign the selected category.");
        check(((ExpenseTransaction) transaction).getReflection() == SpendingReflection.IMPULSE,
                "Console expense workflow should record the selected reflection.");
        check(expenseOutput.toString("UTF-8").contains("Enter a number greater than zero."),
                "Console should reject negative amounts.");

        PersonalTrackerService invalidTransactionService =
                new PersonalTrackerService(new TrackerData());
        try {
            invalidTransactionService.saveTransaction(null, "Income", 0,
                    LocalDate.now(), "Invalid", null, null);
            throw new AssertionError("Invalid transaction amount should not be accepted.");
        } catch (InvalidAmountException expected) {
            check(expected.getMessage() != null,
                    "Invalid transaction amount should have an explanatory error.");
        }
    }

    private static void testSwingNavigation() throws Exception {
        if (GraphicsEnvironment.isHeadless()) {
            System.out.println("GUI navigation smoke test skipped: environment is headless.");
            return;
        }
        PersonalTrackerService service = new PersonalTrackerService(new TrackerData());
        Category food = service.addCategory("Food", "", 100);
        YearMonth month = YearMonth.now();
        service.saveTransaction(null, "Income", 200, month.atDay(1), "Pay", null, null);
        service.saveTransaction(null, "Expense", 95, month.atDay(2),
                "Groceries", food.getId(), SpendingReflection.NECESSARY);

        SwingUtilities.invokeAndWait(() -> {
            PersonalTrackerFrame frame = new PersonalTrackerFrame(service);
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

            tabs.setSelectedIndex(0);
            check(new Color(0xF5, 0xF3, 0xEC).equals(
                    UIManager.getColor("Panel.background")), "Warm Ivory UI default.");
            check(new Color(0x17, 0x3F, 0x35).equals(
                    UIManager.getColor("Button.background")), "Forest Green button default.");
            check(new Color(0xD9, 0xB9, 0x78).equals(
                    UIManager.getColor("Button.focus")), "Muted Gold focus default.");
            check(new Color(0xF5, 0xF3, 0xEC).equals(
                    UIManager.getColor("OptionPane.background")), "Dialog background default.");
            check(new Color(0xA8, 0xBF, 0xA8).equals(
                    tabs.getBackgroundAt(0)), "Selected tab uses Sage Green.");
            check(new Color(0x17, 0x3F, 0x35).equals(
                    tabs.getBackgroundAt(1)), "Unselected tab uses Forest Green.");

            JTable categoryTable = findTable((Container) tabs.getComponentAt(2));
            check(categoryTable != null, "Category table exists.");
            Component nearLimitCell = categoryTable.getCellRenderer(0, 3)
                    .getTableCellRendererComponent(
                            categoryTable, categoryTable.getValueAt(0, 3),
                            false, false, 0, 3);
            check(new Color(0xD9, 0xA4, 0x41).equals(
                    statusBorderColor(nearLimitCell)), "Near-budget cell uses Warning Amber.");

            JTable transactionTable = findTable((Container) tabs.getComponentAt(1));
            check(transactionTable != null, "Transaction table exists.");
            Component incomeCell = transactionTable.getCellRenderer(0, 1)
                    .getTableCellRendererComponent(
                            transactionTable, transactionTable.getValueAt(0, 1),
                            false, false, 0, 1);
            check(new Color(0x23, 0x84, 0x5B).equals(
                    statusBorderColor(incomeCell)), "Income cell uses Success Green.");
            Component expenseCell = transactionTable.getCellRenderer(1, 1)
                    .getTableCellRendererComponent(
                            transactionTable, transactionTable.getValueAt(1, 1),
                            false, false, 1, 1);
            check(new Color(0xC7, 0x5B, 0x55).equals(
                    statusBorderColor(expenseCell)), "Expense cell uses Expense Red.");

            JLabel incomeValue = findLabel(frame.getContentPane(), "200.00");
            JLabel expenseValue = findLabel(frame.getContentPane(), "95.00");
            JLabel balanceValue = findLabel(frame.getContentPane(), "105.00");
            JLabel allowanceValue = findLabel(
                    frame.getContentPane(), moneyForTest(service.getSuggestedWeeklyAllowance(month)));
            check(incomeValue != null
                            && new Color(0x23, 0x84, 0x5B).equals(incomeValue.getForeground()),
                    "Dashboard income metric uses Success Green.");
            check(expenseValue != null
                            && new Color(0xC7, 0x5B, 0x55).equals(expenseValue.getForeground()),
                    "Dashboard expense metric uses Expense Red.");
            check(balanceValue != null
                            && new Color(0x23, 0x84, 0x5B).equals(balanceValue.getForeground()),
                    "Positive balance uses Success Green.");
            check(allowanceValue != null
                            && new Color(0x64, 0x85, 0xB5).equals(allowanceValue.getForeground()),
                    "Weekly allowance metric uses Information Blue.");

            JButton addCategory = findButton(frame.getContentPane(), "Add Category");
            check(addCategory != null, "Primary category button exists.");
            Color baseButton = addCategory.getBackground();
            addCategory.getModel().setRollover(true);
            Color hoverButton = addCategory.getBackground();
            check(!baseButton.equals(hoverButton), "Button hover state changes color.");
            addCategory.getModel().setRollover(false);
            addCategory.getModel().setArmed(true);
            addCategory.getModel().setPressed(true);
            Color pressedButton = addCategory.getBackground();
            check(!baseButton.equals(pressedButton), "Button pressed state changes color.");
            addCategory.getModel().setArmed(false);
            addCategory.getModel().setPressed(false);

            frame.dispose();
        });
    }

    private static JTable findTable(Container parent) {
        for (Component component : parent.getComponents()) {
            if (component instanceof JTable) {
                return (JTable) component;
            }
            if (component instanceof Container) {
                JTable table = findTable((Container) component);
                if (table != null) {
                    return table;
                }
            }
        }
        return null;
    }

    private static JLabel findLabel(Container parent, String text) {
        for (Component component : parent.getComponents()) {
            if (component instanceof JLabel && text.equals(((JLabel) component).getText())) {
                return (JLabel) component;
            }
            if (component instanceof Container) {
                JLabel label = findLabel((Container) component, text);
                if (label != null) {
                    return label;
                }
            }
        }
        return null;
    }

    private static JButton findButton(Container parent, String text) {
        for (Component component : parent.getComponents()) {
            if (component instanceof JButton && text.equals(((JButton) component).getText())) {
                return (JButton) component;
            }
            if (component instanceof Container) {
                JButton button = findButton((Container) component, text);
                if (button != null) {
                    return button;
                }
            }
        }
        return null;
    }

    private static Color statusBorderColor(Component component) {
        if (!(component instanceof JLabel)) {
            return null;
        }
        javax.swing.border.Border border = ((JLabel) component).getBorder();
        if (border instanceof CompoundBorder) {
            javax.swing.border.Border outside = ((CompoundBorder) border).getOutsideBorder();
            if (outside instanceof MatteBorder) {
                return ((MatteBorder) outside).getMatteColor();
            }
        }
        return null;
    }

    private static String moneyForTest(double value) {
        return String.format(java.util.Locale.US, "%.2f", value);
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
