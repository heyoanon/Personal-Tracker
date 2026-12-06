import java.time.LocalDate;
import java.time.YearMonth;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class PersonalTrackerService {
    private final TrackerData data;

    public PersonalTrackerService(TrackerData data) {
        if (data == null) {
            throw new IllegalArgumentException("Tracker data is required.");
        }
        this.data = data;
    }

    TrackerData getData() {
        return data;
    }

    User getUser() {
        return data.getUser();
    }

    void updateProfile(String userId, String name, String email) {
        if (userId == null || !userId.trim().equals(data.getUser().getUserId())) {
            throw new IllegalArgumentException("The user ID cannot be changed.");
        }
        data.getUser().updateProfile(name, email);
    }

    List<Category> getCategories() {
        return data.getCategories();
    }

    Category addCategory(String name, String description, double budgetLimit) {
        validateUniqueCategoryName(name, null);
        Category category = new Category(name, description, budgetLimit);
        data.addCategory(category);
        return category;
    }

    void updateCategory(String id, String name, String description, double budgetLimit) {
        Category category = findCategory(id);
        validateUniqueCategoryName(name, id);
        category.updateDetails(name, description, budgetLimit);
    }

    void deleteCategory(String id) {
        Category category = findCategory(id);
        for (Transaction transaction : data.getAccount().getTransactions()) {
            if (category.equals(transaction.getCategory())) {
                throw new IllegalArgumentException(
                        "This category is used by a transaction and cannot be deleted.");
            }
        }
        if (!data.removeCategory(id)) {
            throw new IllegalArgumentException("Category no longer exists.");
        }
    }

    List<Transaction> getTransactions() {
        return data.getAccount().getTransactions();
    }

    Transaction saveTransaction(String id, String type, double amount, LocalDate date,
            String description, String categoryId, SpendingReflection reflection)
            throws InvalidAmountException {
        Transaction transaction;
        if ("Income".equals(type)) {
            transaction = id == null
                    ? new IncomeTransaction(amount, date, description)
                    : new IncomeTransaction(id, amount, date, description);
        } else if ("Expense".equals(type)) {
            Category category = findCategory(categoryId);
            transaction = id == null
                    ? new ExpenseTransaction(amount, date, description, category, reflection)
                    : new ExpenseTransaction(id, amount, date, description, category, reflection);
        } else {
            throw new IllegalArgumentException("Choose Income or Expense.");
        }

        if (id == null) {
            data.getAccount().addTransaction(transaction);
        } else {
            data.getAccount().replaceTransaction(id, transaction);
        }
        if (transaction instanceof ExpenseTransaction) {
            data.removeNoSpendDay(transaction.getDate());
        }
        return transaction;
    }

    void deleteTransaction(String id) {
        if (!data.getAccount().removeTransaction(id)) {
            throw new IllegalArgumentException("Transaction no longer exists.");
        }
    }

    void recordNoSpendDay(LocalDate date) {
        if (date == null || date.isAfter(LocalDate.now())) {
            throw new IllegalArgumentException("Choose today or a date in the past.");
        }
        for (Transaction transaction : getTransactions()) {
            if (transaction instanceof ExpenseTransaction && transaction.getDate().equals(date)) {
                throw new IllegalArgumentException(
                        "This date has an expense transaction and cannot be marked no-spend.");
            }
        }
        data.addNoSpendDay(date);
    }

    void removeNoSpendDay(LocalDate date) {
        data.removeNoSpendDay(date);
    }

    MonthlySummary getMonthlySummary(YearMonth month) {
        if (month == null) {
            throw new IllegalArgumentException("Choose a month.");
        }

        double income = 0;
        double expenses = 0;
        Map<Category, Double> byCategory = new LinkedHashMap<>();
        Map<SpendingReflection, Double> byReflection =
                new EnumMap<SpendingReflection, Double>(SpendingReflection.class);
        for (Category category : getCategories()) {
            byCategory.put(category, 0.0);
        }
        for (SpendingReflection reflection : SpendingReflection.values()) {
            byReflection.put(reflection, 0.0);
        }

        for (Transaction transaction : getTransactions()) {
            if (!YearMonth.from(transaction.getDate()).equals(month)) {
                continue;
            }
            if ("Income".equals(transaction.getTransactionType())) {
                income += transaction.getAmount();
            } else if ("Expense".equals(transaction.getTransactionType())) {
                expenses += transaction.getAmount();
                Category category = transaction.getCategory();
                if (category != null) {
                    Double categoryTotal = byCategory.get(category);
                    byCategory.put(category, (categoryTotal == null ? 0 : categoryTotal)
                            + transaction.getAmount());
                }
                ExpenseTransaction expense = (ExpenseTransaction) transaction;
                byReflection.put(expense.getReflection(),
                        byReflection.get(expense.getReflection()) + expense.getAmount());
            }
        }

        int noSpendDays = 0;
        for (LocalDate day : data.getNoSpendDays()) {
            if (YearMonth.from(day).equals(month)) {
                noSpendDays++;
            }
        }
        return new MonthlySummary(month, income, expenses, byCategory, byReflection, noSpendDays);
    }

    double getSuggestedWeeklyAllowance(YearMonth month) {
        LocalDate today = LocalDate.now();
        YearMonth currentMonth = YearMonth.from(today);
        if (month.isBefore(currentMonth)) {
            return 0;
        }
        LocalDate firstRemainingDay = month.isAfter(currentMonth) ? month.atDay(1) : today;
        long daysRemaining = ChronoUnit.DAYS.between(firstRemainingDay, month.atEndOfMonth()) + 1;
        long weeksRemaining = (daysRemaining + 6) / 7;
        double remaining = getMonthlySummary(month).getRemainingBalance();
        if (weeksRemaining <= 0 || remaining <= 0) {
            return 0;
        }
        return remaining / weeksRemaining;
    }

    List<LocalDate> getNoSpendDays(YearMonth month) {
        List<LocalDate> days = new ArrayList<>();
        for (LocalDate day : data.getNoSpendDays()) {
            if (YearMonth.from(day).equals(month)) {
                days.add(day);
            }
        }
        java.util.Collections.sort(days);
        return days;
    }

    private Category findCategory(String id) {
        if (id == null) {
            throw new IllegalArgumentException("Choose a category.");
        }
        for (Category category : getCategories()) {
            if (category.getId().equals(id)) {
                return category;
            }
        }
        throw new IllegalArgumentException("The selected category no longer exists.");
    }

    private void validateUniqueCategoryName(String name, String exceptId) {
        if (name == null || name.trim().isEmpty()) {
            throw new IllegalArgumentException("Category name cannot be empty.");
        }
        for (Category category : getCategories()) {
            if (!category.getId().equals(exceptId)
                    && category.getCategoryName().equalsIgnoreCase(name.trim())) {
                throw new IllegalArgumentException("A category with this name already exists.");
            }
        }
    }
}
