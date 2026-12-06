import java.io.Serializable;
import java.time.LocalDate;
import java.util.UUID;

public abstract class Transaction implements Serializable {
    private static final long serialVersionUID = 1L;

    private final String id;
    private final double amount;
    private final LocalDate date;
    private final String description;
    private final Category category;

    protected Transaction(double amount, LocalDate date, String description, Category category)
            throws InvalidAmountException {
        this(UUID.randomUUID().toString(), amount, date, description, category);
    }

    protected Transaction(String id, double amount, LocalDate date, String description,
            Category category) throws InvalidAmountException {
        if (!(amount > 0) || Double.isInfinite(amount)) {
            throw new InvalidAmountException("Transaction amount must be a positive number.");
        }
        if (date == null) {
            throw new IllegalArgumentException("Transaction date is required.");
        }
        if (description == null || description.trim().isEmpty()) {
            throw new IllegalArgumentException("Transaction description cannot be empty.");
        }
        this.id = id;
        this.amount = amount;
        this.date = date;
        this.description = description.trim();
        this.category = category;
    }

    public String getId() {
        return id;
    }

    public double getAmount() {
        return amount;
    }

    public LocalDate getDate() {
        return date;
    }

    public String getDescription() {
        return description;
    }

    public Category getCategory() {
        return category;
    }

    public abstract String getTransactionType();
}
