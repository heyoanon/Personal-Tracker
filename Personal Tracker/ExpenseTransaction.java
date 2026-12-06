import java.time.LocalDate;

public class ExpenseTransaction extends Transaction {
    private static final long serialVersionUID = 1L;

    private final SpendingReflection reflection;

    public ExpenseTransaction(double amount, LocalDate date, String description, Category category,
            SpendingReflection reflection) throws InvalidAmountException {
        this(null, amount, date, description, category, reflection);
    }

    ExpenseTransaction(String id, double amount, LocalDate date, String description,
            Category category, SpendingReflection reflection) throws InvalidAmountException {
        super(id == null ? java.util.UUID.randomUUID().toString() : id,
                amount, date, description, requireCategory(category));
        if (reflection == null) {
            throw new IllegalArgumentException("Choose a spending reflection.");
        }
        this.reflection = reflection;
    }

    public ExpenseTransaction(double amount, String date, String description, Category category)
            throws InvalidAmountException {
        this(amount, LocalDate.parse(date), description, category, SpendingReflection.NECESSARY);
    }

    public SpendingReflection getReflection() {
        return reflection;
    }

    @Override
    public String getTransactionType() {
        return "Expense";
    }

    private static Category requireCategory(Category category) {
        if (category == null) {
            throw new IllegalArgumentException("An expense must have a category.");
        }
        return category;
    }
}
