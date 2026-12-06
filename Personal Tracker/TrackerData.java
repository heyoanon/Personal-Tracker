import java.io.Serializable;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

public class TrackerData implements Serializable {
    private static final long serialVersionUID = 1L;

    private final User user = new User("local-user", "Personal Tracker User", "");
    private final Account account = new Account();
    private final List<Category> categories = new ArrayList<>();
    private final Set<LocalDate> noSpendDays = new LinkedHashSet<>();

    public User getUser() {
        return user;
    }

    public Account getAccount() {
        return account;
    }

    public List<Category> getCategories() {
        return Collections.unmodifiableList(categories);
    }

    public Set<LocalDate> getNoSpendDays() {
        return Collections.unmodifiableSet(noSpendDays);
    }

    void addCategory(Category category) {
        categories.add(category);
    }

    boolean removeCategory(String id) {
        for (int i = 0; i < categories.size(); i++) {
            if (categories.get(i).getId().equals(id)) {
                categories.remove(i);
                return true;
            }
        }
        return false;
    }

    void addNoSpendDay(LocalDate date) {
        noSpendDays.add(date);
    }

    void removeNoSpendDay(LocalDate date) {
        noSpendDays.remove(date);
    }
}
