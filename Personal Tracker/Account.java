import java.io.Serializable;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class Account implements Serializable {
    private static final long serialVersionUID = 1L;

    private final List<Transaction> transactions = new ArrayList<>();

    public List<Transaction> getTransactions() {
        return Collections.unmodifiableList(transactions);
    }

    void addTransaction(Transaction transaction) {
        transactions.add(transaction);
    }

    void replaceTransaction(String id, Transaction replacement) {
        for (int i = 0; i < transactions.size(); i++) {
            if (transactions.get(i).getId().equals(id)) {
                transactions.set(i, replacement);
                return;
            }
        }
        throw new IllegalArgumentException("Transaction no longer exists.");
    }

    boolean removeTransaction(String id) {
        for (int i = 0; i < transactions.size(); i++) {
            if (transactions.get(i).getId().equals(id)) {
                transactions.remove(i);
                return true;
            }
        }
        return false;
    }

    public double getBalance() {
        double balance = 0;
        for (Transaction transaction : transactions) {
            if ("Income".equals(transaction.getTransactionType())) {
                balance += transaction.getAmount();
            } else {
                balance -= transaction.getAmount();
            }
        }
        return balance;
    }

    public double getBalance(YearMonth month) {
        double balance = 0;
        for (Transaction transaction : transactions) {
            if (YearMonth.from(transaction.getDate()).equals(month)) {
                if ("Income".equals(transaction.getTransactionType())) {
                    balance += transaction.getAmount();
                } else {
                    balance -= transaction.getAmount();
                }
            }
        }
        return balance;
    }
}
