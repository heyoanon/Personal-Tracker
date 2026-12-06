import java.time.YearMonth;
import java.util.Collections;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.Map;

public class MonthlySummary {
    private final YearMonth period;
    private final double totalIncome;
    private final double totalExpenses;
    private final Map<Category, Double> expensesByCategory;
    private final Map<SpendingReflection, Double> expensesByReflection;
    private final int noSpendDays;

    MonthlySummary(YearMonth period, double totalIncome, double totalExpenses,
            Map<Category, Double> expensesByCategory,
            Map<SpendingReflection, Double> expensesByReflection, int noSpendDays) {
        this.period = period;
        this.totalIncome = totalIncome;
        this.totalExpenses = totalExpenses;
        this.expensesByCategory = Collections.unmodifiableMap(
                new LinkedHashMap<Category, Double>(expensesByCategory));
        EnumMap<SpendingReflection, Double> reflectionCopy =
                new EnumMap<SpendingReflection, Double>(SpendingReflection.class);
        reflectionCopy.putAll(expensesByReflection);
        this.expensesByReflection = Collections.unmodifiableMap(reflectionCopy);
        this.noSpendDays = noSpendDays;
    }

    public YearMonth getPeriod() {
        return period;
    }

    public double getTotalIncome() {
        return totalIncome;
    }

    public double getTotalExpenses() {
        return totalExpenses;
    }

    public double getRemainingBalance() {
        return totalIncome - totalExpenses;
    }

    public double getExpensesForCategory(Category category) {
        Double amount = expensesByCategory.get(category);
        return amount == null ? 0 : amount;
    }

    public Map<Category, Double> getExpensesByCategory() {
        return expensesByCategory;
    }

    public double getExpensesForReflection(SpendingReflection reflection) {
        Double amount = expensesByReflection.get(reflection);
        return amount == null ? 0 : amount;
    }

    public int getNoSpendDays() {
        return noSpendDays;
    }
}
