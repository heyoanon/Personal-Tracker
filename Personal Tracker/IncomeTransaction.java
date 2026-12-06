import java.time.LocalDate;

public class IncomeTransaction extends Transaction {
    private static final long serialVersionUID = 1L;

    public IncomeTransaction(double amount, LocalDate date, String description) throws InvalidAmountException {
        this(amount, date, description, null);
    }

    public IncomeTransaction(double amount, LocalDate date, String description, Category category)
            throws InvalidAmountException {
        super(amount, date, description, category);
    }

    IncomeTransaction(String id, double amount, LocalDate date, String description)
            throws InvalidAmountException {
        super(id, amount, date, description, null);
    }

    public IncomeTransaction(double amount, String date, String description, Category category)
            throws InvalidAmountException {
        this(amount, LocalDate.parse(date), description, category);
    }

    @Override
    public String getTransactionType() {
        return "Income";
    }
}
