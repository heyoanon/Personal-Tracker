import java.io.PrintStream;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.format.DateTimeParseException;
import java.util.List;
import java.util.Scanner;

public class PersonalTrackerConsole {
    private final PersonalTrackerService service;
    private final Scanner scanner;
    private final PrintStream output;

    public PersonalTrackerConsole(PersonalTrackerService service, Scanner scanner) {
        this(service, scanner, System.out);
    }

    PersonalTrackerConsole(PersonalTrackerService service, Scanner scanner, PrintStream output) {
        if (service == null || scanner == null || output == null) {
            throw new IllegalArgumentException("Service, scanner, and output are required.");
        }
        this.service = service;
        this.scanner = scanner;
        this.output = output;
    }

    public void run() {
        boolean running = true;
        while (running) {
            printMenu();
            String choice = readLine("Choose an option: ");
            if (choice == null) {
                output.println("\nInput ended. Returning to the startup menu.");
                return;
            }

            try {
                switch (choice.trim()) {
                    case "1":
                        viewProfile();
                        break;
                    case "2":
                        updateProfile();
                        break;
                    case "3":
                        viewCategories();
                        break;
                    case "4":
                        addCategory();
                        break;
                    case "5":
                        updateCategory();
                        break;
                    case "6":
                        deleteCategory();
                        break;
                    case "7":
                        viewTransactions();
                        break;
                    case "8":
                        addIncome();
                        break;
                    case "9":
                        addExpense();
                        break;
                    case "10":
                        deleteTransaction();
                        break;
                    case "11":
                        viewMonthlySummary();
                        break;
                    case "12":
                        viewNoSpendDays();
                        break;
                    case "13":
                        recordNoSpendDay();
                        break;
                    case "14":
                        removeNoSpendDay();
                        break;
                    case "15":
                        viewWeeklyAllowance();
                        break;
                    case "0":
                        output.println("Goodbye.");
                        running = false;
                        break;
                    default:
                        output.println("Enter a number from 0 to 15.");
                }
            } catch (InvalidAmountException | IllegalArgumentException e) {
                output.println("Could not complete the operation: " + e.getMessage());
            }
            output.println();
        }
    }

    private void printMenu() {
        output.println("=== Personal Tracker ===");
        output.println("1. View profile");
        output.println("2. Update profile");
        output.println("3. View categories");
        output.println("4. Add category");
        output.println("5. Update category");
        output.println("6. Delete category");
        output.println("7. View transactions");
        output.println("8. Add income");
        output.println("9. Add expense");
        output.println("10. Delete transaction");
        output.println("11. View monthly summary");
        output.println("12. View no-spend days");
        output.println("13. Record no-spend day");
        output.println("14. Remove no-spend day");
        output.println("15. View suggested weekly allowance");
        output.println("0. Exit");
    }

    private void viewProfile() {
        User user = service.getUser();
        output.println("Profile");
        output.println("User ID: " + user.getUserId());
        output.println("Name: " + user.getName());
        output.println("Email: " + user.getEmail());
    }

    private void updateProfile() {
        String name = readRequiredText("Name: ");
        if (name == null) {
            return;
        }
        String email = readLine("Email (optional): ");
        if (email == null) {
            return;
        }
        service.updateProfile(service.getUser().getUserId(), name, email);
        output.println("Profile updated.");
    }

    private void viewCategories() {
        List<Category> categories = service.getCategories();
        if (categories.isEmpty()) {
            output.println("No categories have been added.");
            return;
        }
        output.println("Categories:");
        for (int i = 0; i < categories.size(); i++) {
            Category category = categories.get(i);
            output.printf("%d. %s - %s | monthly limit: %.2f%n",
                    i + 1, category.getCategoryName(), category.getDescription(),
                    category.getMonthlyBudgetLimit());
        }
    }

    private void addCategory() {
        String name = readRequiredText("Category name: ");
        if (name == null) {
            return;
        }
        String description = readLine("Description (optional): ");
        if (description == null) {
            return;
        }
        Double budget = readPositiveAmount("Positive monthly budget limit: ");
        if (budget == null) {
            return;
        }
        service.addCategory(name, description, budget);
        output.println("Category added.");
    }

    private void updateCategory() {
        Category category = chooseCategory();
        if (category == null) {
            return;
        }
        String name = readRequiredText("New category name: ");
        if (name == null) {
            return;
        }
        String description = readLine("New description: ");
        if (description == null) {
            return;
        }
        Double budget = readPositiveAmount("New positive monthly budget limit: ");
        if (budget == null) {
            return;
        }
        service.updateCategory(category.getId(), name, description, budget);
        output.println("Category updated.");
    }

    private void deleteCategory() {
        Category category = chooseCategory();
        if (category == null) {
            return;
        }
        service.deleteCategory(category.getId());
        output.println("Category deleted.");
    }

    private void viewTransactions() {
        List<Transaction> transactions = service.getTransactions();
        if (transactions.isEmpty()) {
            output.println("No transactions have been recorded.");
            return;
        }
        output.println("Transactions:");
        for (int i = 0; i < transactions.size(); i++) {
            Transaction transaction = transactions.get(i);
            String category = transaction.getCategory() == null
                    ? "--" : transaction.getCategory().getCategoryName();
            String reflection = transaction instanceof ExpenseTransaction
                    ? ((ExpenseTransaction) transaction).getReflection().toString() : "--";
            output.printf("%d. %s | %s | %.2f | %s | category: %s | reflection: %s%n",
                    i + 1, transaction.getDate(), transaction.getTransactionType(),
                    transaction.getAmount(), transaction.getDescription(), category, reflection);
        }
    }

    private void addIncome() throws InvalidAmountException {
        Double amount = readPositiveAmount("Positive income amount: ");
        if (amount == null) {
            return;
        }
        LocalDate date = readDate("Date (yyyy-MM-dd): ");
        if (date == null) {
            return;
        }
        String description = readRequiredText("Description: ");
        if (description == null) {
            return;
        }
        service.saveTransaction(null, "Income", amount, date, description, null, null);
        output.println("Income recorded.");
    }

    private void addExpense() throws InvalidAmountException {
        if (service.getCategories().isEmpty()) {
            output.println("Add a category before recording an expense.");
            return;
        }
        Double amount = readPositiveAmount("Positive expense amount: ");
        if (amount == null) {
            return;
        }
        LocalDate date = readDate("Date (yyyy-MM-dd): ");
        if (date == null) {
            return;
        }
        String description = readRequiredText("Description: ");
        if (description == null) {
            return;
        }
        Category category = chooseCategory();
        if (category == null) {
            return;
        }
        SpendingReflection reflection = chooseReflection();
        if (reflection == null) {
            return;
        }
        service.saveTransaction(null, "Expense", amount, date, description,
                category.getId(), reflection);
        output.println("Expense recorded.");
    }

    private void deleteTransaction() {
        List<Transaction> transactions = service.getTransactions();
        if (transactions.isEmpty()) {
            output.println("There are no transactions to delete.");
            return;
        }
        viewTransactions();
        Integer selection = readSelection("Transaction number to delete: ", transactions.size());
        if (selection == null) {
            return;
        }
        service.deleteTransaction(transactions.get(selection - 1).getId());
        output.println("Transaction deleted.");
    }

    private void viewMonthlySummary() {
        YearMonth month = readMonth("Month (yyyy-MM): ");
        if (month == null) {
            return;
        }
        MonthlySummary summary = service.getMonthlySummary(month);
        output.println("Monthly summary for " + month);
        output.printf("Income: %.2f%nExpenses: %.2f%nRemaining balance: %.2f%n",
                summary.getTotalIncome(), summary.getTotalExpenses(),
                summary.getRemainingBalance());
        output.println("Expenses by category:");
        for (Category category : service.getCategories()) {
            output.printf("- %s: %.2f%n", category.getCategoryName(),
                    summary.getExpensesForCategory(category));
        }
        output.println("Expenses by reflection:");
        for (SpendingReflection reflection : SpendingReflection.values()) {
            output.printf("- %s: %.2f%n", reflection,
                    summary.getExpensesForReflection(reflection));
        }
        output.println("No-spend days: " + summary.getNoSpendDays());
    }

    private void viewNoSpendDays() {
        YearMonth month = readMonth("Month (yyyy-MM): ");
        if (month == null) {
            return;
        }
        List<LocalDate> days = service.getNoSpendDays(month);
        if (days.isEmpty()) {
            output.println("No no-spend days recorded for " + month + ".");
            return;
        }
        output.println("No-spend days for " + month + ":");
        for (int i = 0; i < days.size(); i++) {
            output.println((i + 1) + ". " + days.get(i));
        }
    }

    private void recordNoSpendDay() {
        LocalDate date = readDate("No-spend date (yyyy-MM-dd): ");
        if (date == null) {
            return;
        }
        service.recordNoSpendDay(date);
        output.println("No-spend day recorded.");
    }

    private void removeNoSpendDay() {
        YearMonth month = readMonth("Month (yyyy-MM): ");
        if (month == null) {
            return;
        }
        List<LocalDate> days = service.getNoSpendDays(month);
        if (days.isEmpty()) {
            output.println("No no-spend days recorded for " + month + ".");
            return;
        }
        for (int i = 0; i < days.size(); i++) {
            output.println((i + 1) + ". " + days.get(i));
        }
        Integer selection = readSelection("Date number to remove: ", days.size());
        if (selection == null) {
            return;
        }
        service.removeNoSpendDay(days.get(selection - 1));
        output.println("No-spend day removed.");
    }

    private void viewWeeklyAllowance() {
        YearMonth month = readMonth("Month (yyyy-MM): ");
        if (month == null) {
            return;
        }
        output.printf("Suggested weekly allowance for %s: %.2f%n",
                month, service.getSuggestedWeeklyAllowance(month));
    }

    private Category chooseCategory() {
        List<Category> categories = service.getCategories();
        if (categories.isEmpty()) {
            output.println("No categories have been added.");
            return null;
        }
        for (int i = 0; i < categories.size(); i++) {
            output.println((i + 1) + ". " + categories.get(i).getCategoryName());
        }
        Integer selection = readSelection("Category number: ", categories.size());
        return selection == null ? null : categories.get(selection - 1);
    }

    private SpendingReflection chooseReflection() {
        SpendingReflection[] reflections = SpendingReflection.values();
        for (int i = 0; i < reflections.length; i++) {
            output.println((i + 1) + ". " + reflections[i]);
        }
        Integer selection = readSelection("Spending reflection number: ", reflections.length);
        return selection == null ? null : reflections[selection - 1];
    }

    private String readRequiredText(String prompt) {
        while (true) {
            String value = readLine(prompt);
            if (value == null) {
                return null;
            }
            if (!value.trim().isEmpty()) {
                return value.trim();
            }
            output.println("This value cannot be empty.");
        }
    }

    private Double readPositiveAmount(String prompt) {
        while (true) {
            String value = readLine(prompt);
            if (value == null) {
                return null;
            }
            try {
                double amount = Double.parseDouble(value.trim());
                if (amount > 0 && !Double.isInfinite(amount)) {
                    return amount;
                }
            } catch (NumberFormatException e) {
                output.println("Enter a valid number.");
                continue;
            }
            output.println("Enter a number greater than zero.");
        }
    }

    private LocalDate readDate(String prompt) {
        while (true) {
            String value = readLine(prompt);
            if (value == null) {
                return null;
            }
            try {
                return LocalDate.parse(value.trim());
            } catch (DateTimeParseException e) {
                output.println("Enter the date as yyyy-MM-dd.");
            }
        }
    }

    private YearMonth readMonth(String prompt) {
        while (true) {
            String value = readLine(prompt);
            if (value == null) {
                return null;
            }
            try {
                return YearMonth.parse(value.trim());
            } catch (DateTimeParseException e) {
                output.println("Enter the month as yyyy-MM.");
            }
        }
    }

    private Integer readSelection(String prompt, int maximum) {
        while (true) {
            String value = readLine(prompt);
            if (value == null) {
                return null;
            }
            try {
                int selection = Integer.parseInt(value.trim());
                if (selection >= 1 && selection <= maximum) {
                    return selection;
                }
            } catch (NumberFormatException e) {
                output.println("Enter a whole number from 1 to " + maximum + ".");
                continue;
            }
            output.println("Choose a number from 1 to " + maximum + ".");
        }
    }

    private String readLine(String prompt) {
        output.print(prompt);
        if (!scanner.hasNextLine()) {
            return null;
        }
        return scanner.nextLine();
    }
}
