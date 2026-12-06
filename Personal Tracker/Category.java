import java.io.Serializable;
import java.util.UUID;

public class Category implements Serializable {
    private static final long serialVersionUID = 1L;

    private final String id;
    private String categoryName;
    private String description;
    private double monthlyBudgetLimit;

    public Category(String categoryName, String description, double monthlyBudgetLimit) {
        this(UUID.randomUUID().toString(), categoryName, description, monthlyBudgetLimit);
    }

    Category(String id, String categoryName, String description, double monthlyBudgetLimit) {
        this.id = id;
        updateDetails(categoryName, description, monthlyBudgetLimit);
    }

    public String getId() {
        return id;
    }

    public String getCategoryName() {
        return categoryName;
    }

    public String getDescription() {
        return description;
    }

    public double getMonthlyBudgetLimit() {
        return monthlyBudgetLimit;
    }

    public void updateDetails(String categoryName, String description, double monthlyBudgetLimit) {
        if (categoryName == null || categoryName.trim().isEmpty()) {
            throw new IllegalArgumentException("Category name cannot be empty.");
        }
        if (!(monthlyBudgetLimit > 0) || Double.isInfinite(monthlyBudgetLimit)) {
            throw new IllegalArgumentException("Budget limit must be a positive number.");
        }
        this.categoryName = categoryName.trim();
        this.description = description == null ? "" : description.trim();
        this.monthlyBudgetLimit = monthlyBudgetLimit;
    }

    @Override
    public String toString() {
        return categoryName;
    }

    @Override
    public boolean equals(Object other) {
        if (this == other) {
            return true;
        }
        if (!(other instanceof Category)) {
            return false;
        }
        Category category = (Category) other;
        return id.equals(category.id);
    }

    @Override
    public int hashCode() {
        return id.hashCode();
    }
}
