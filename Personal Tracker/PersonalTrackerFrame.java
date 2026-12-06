import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Container;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.GridLayout;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.format.DateTimeParseException;
import java.util.List;
import javax.swing.JButton;
import javax.swing.BorderFactory;
import javax.swing.JComboBox;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTabbedPane;
import javax.swing.JTable;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.table.DefaultTableModel;
import javax.swing.border.LineBorder;

public class PersonalTrackerFrame extends JFrame {
    private static final long serialVersionUID = 1L;
    private static final Color FOREST_GREEN = new Color(0x17, 0x3F, 0x35);
    private static final Color SAGE_GREEN = new Color(0xA8, 0xBF, 0xA8);
    private static final Color WARM_IVORY = new Color(0xF5, 0xF3, 0xEC);
    private static final Color MUTED_GOLD = new Color(0xD9, 0xB9, 0x78);
    private static final Color CHARCOAL = new Color(0x30, 0x3A, 0x36);
    private static final Color SUCCESS_GREEN = new Color(0x23, 0x84, 0x5B);
    private static final Color WARNING_AMBER = new Color(0xD9, 0xA4, 0x41);
    private static final Color EXPENSE_RED = new Color(0xC7, 0x5B, 0x55);
    private static final Color INFORMATION_BLUE = new Color(0x64, 0x85, 0xB5);
    private static final Color PANEL_WHITE = new Color(0xFF, 0xFE, 0xFA);
    private static final Color BORDER_COLOR = new Color(0xD8, 0xD9, 0xD1);
    private static final Font BODY_FONT = new Font("SansSerif", Font.PLAIN, 14);
    private static final Font HEADING_FONT = new Font("SansSerif", Font.BOLD, 20);

    private final PersonalTrackerService service;
    private final TrackerStorage storage;
    private final JComboBox<YearMonth> monthSelector = new JComboBox<>();
    private final JTextArea dashboardText = readOnlyArea();
    private final JTextArea reflectionText = readOnlyArea();
    private final JTextArea noSpendText = readOnlyArea();
    private JTable categoryTable;
    private final DefaultTableModel categoryModel = tableModel(
            "Category", "Description", "Monthly limit", "Spent this month", "Remaining");
    private final DefaultTableModel transactionModel = tableModel(
            "Date", "Type", "Description", "Category", "Reflection", "Amount");
    private final JTextField profileId = new JTextField();
    private final JTextField profileName = new JTextField();
    private final JTextField profileEmail = new JTextField();

    public PersonalTrackerFrame(PersonalTrackerService service, TrackerStorage storage) {
        super("Personal Tracker");
        this.service = service;
        this.storage = storage;
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setMinimumSize(new Dimension(760, 520));
        setSize(900, 620);
        setLocationRelativeTo(null);

        JTabbedPane tabs = new JTabbedPane();
        tabs.addTab("Dashboard", buildDashboard());
        tabs.addTab("Transactions", buildTransactions());
        tabs.addTab("Categories", buildCategories());
        tabs.addTab("No-Spend Days", buildNoSpendDays());
        tabs.addTab("Spending Reflection", buildReflection());
        tabs.addTab("Profile", buildProfile());
        tabs.setFont(BODY_FONT.deriveFont(Font.BOLD));
        tabs.setBackground(FOREST_GREEN);
        tabs.setForeground(WARM_IVORY);
        updateTabColors(tabs, 0);
        tabs.addChangeListener(event -> updateTabColors(
                tabs, tabs.getSelectedIndex()));
        getContentPane().setBackground(WARM_IVORY);
        add(tabs);
        refreshAll();
    }

    private JPanel buildDashboard() {
        JPanel panel = pagePanel();
        JPanel top = new JPanel(new BorderLayout(12, 0));
        top.setOpaque(false);
        top.add(sectionHeader("Monthly Overview",
                "A simple summary of your recorded income, spending, and budgets."),
                BorderLayout.CENTER);
        JPanel monthPanel = new JPanel();
        monthPanel.setOpaque(false);
        monthPanel.add(new JLabel("Month:"));
        YearMonth current = YearMonth.now();
        for (int i = 0; i < 12; i++) {
            monthSelector.addItem(current.minusMonths(i));
        }
        monthSelector.addActionListener(event -> refreshAll());
        monthPanel.add(monthSelector);
        top.add(monthPanel, BorderLayout.EAST);
        panel.add(top, BorderLayout.NORTH);
        JScrollPane scroll = new JScrollPane(dashboardText);
        scroll.setBorder(BorderFactory.createLineBorder(BORDER_COLOR));
        panel.add(scroll, BorderLayout.CENTER);
        stylePage(panel);
        return panel;
    }

    private JPanel buildCategories() {
        JPanel panel = pagePanel();
        panel.add(sectionHeader("Categories and Budgets",
                "Set monthly limits and review actual spending by category."),
                BorderLayout.NORTH);
        categoryTable = new JTable(categoryModel);
        panel.add(new JScrollPane(categoryTable), BorderLayout.CENTER);
        JPanel buttons = new JPanel();
        buttons.setOpaque(false);
        addButton(buttons, "Add Category", () -> showCategoryDialog(null));
        addButton(buttons, "Edit Selected", () -> {
            Category category = selectedCategory();
            if (category != null) {
                showCategoryDialog(category);
            }
        });
        addButton(buttons, "Delete Selected", () -> deleteSelectedCategory());
        panel.add(buttons, BorderLayout.SOUTH);
        stylePage(panel);
        return panel;
    }

    private JPanel buildTransactions() {
        JPanel panel = pagePanel();
        panel.add(sectionHeader("Transactions",
                "Record income and expenses, then review or update entries."),
                BorderLayout.NORTH);
        JTable table = new JTable(transactionModel);
        panel.add(new JScrollPane(table), BorderLayout.CENTER);
        JPanel buttons = new JPanel();
        buttons.setOpaque(false);
        addButton(buttons, "Add Transaction", () -> showTransactionDialog(null));
        addButton(buttons, "Edit Selected", () -> {
            Transaction transaction = selectedTransaction(table);
            if (transaction != null) {
                showTransactionDialog(transaction);
            }
        });
        addButton(buttons, "Delete Selected", () -> deleteSelectedTransaction(table));
        panel.add(buttons, BorderLayout.SOUTH);
        stylePage(panel);
        return panel;
    }

    private JPanel buildNoSpendDays() {
        JPanel panel = pagePanel();
        panel.add(sectionHeader("No-Spend Days",
                "Record and review days when you did not make any purchases."),
                BorderLayout.NORTH);
        panel.add(new JScrollPane(noSpendText), BorderLayout.CENTER);
        JPanel buttons = new JPanel();
        buttons.setOpaque(false);
        addButton(buttons, "Record No-Spend Day", () -> recordNoSpendDay());
        addButton(buttons, "Remove Date", () -> removeNoSpendDay());
        panel.add(buttons, BorderLayout.SOUTH);
        stylePage(panel);
        return panel;
    }

    private JPanel buildReflection() {
        JPanel panel = pagePanel();
        panel.add(sectionHeader("Spending Reflection",
                "Review expense totals by how you classified each purchase."),
                BorderLayout.NORTH);
        panel.add(new JScrollPane(reflectionText), BorderLayout.CENTER);
        stylePage(panel);
        return panel;
    }

    private JPanel buildProfile() {
        JPanel panel = pagePanel();
        panel.add(sectionHeader("Profile",
                "Update the name and optional email shown in your tracker."),
                BorderLayout.NORTH);
        JPanel fields = new JPanel(new GridLayout(3, 2, 8, 8));
        fields.setOpaque(false);
        profileId.setEditable(false);
        fields.add(new JLabel("User ID:"));
        fields.add(profileId);
        fields.add(new JLabel("Name:"));
        fields.add(profileName);
        fields.add(new JLabel("Email (optional):"));
        fields.add(profileEmail);
        panel.add(fields, BorderLayout.NORTH);
        JButton save = new JButton("Save Profile");
        save.addActionListener(event -> runChange(() -> service.updateProfile(
                profileId.getText(), profileName.getText(), profileEmail.getText())));
        panel.add(save, BorderLayout.SOUTH);
        stylePage(panel);
        return panel;
    }

    private void refreshAll() {
        YearMonth month = selectedMonth();
        MonthlySummary summary = service.getMonthlySummary(month);
        refreshDashboard(summary, month);
        refreshCategories(summary);
        refreshTransactions();
        refreshNoSpendDays(month);
        refreshReflections(summary);
        profileId.setText(service.getUser().getUserId());
        profileName.setText(service.getUser().getName());
        profileEmail.setText(service.getUser().getEmail());
    }

    private void refreshDashboard(MonthlySummary summary, YearMonth month) {
        StringBuilder text = new StringBuilder();
        text.append("Welcome, ").append(service.getUser().getName()).append("\n");
        text.append("Period: ").append(month).append("\n\n");
        text.append("Recorded income: ").append(money(summary.getTotalIncome())).append("\n");
        text.append("Recorded expenses: ").append(money(summary.getTotalExpenses())).append("\n");
        text.append("Remaining balance: ").append(money(summary.getRemainingBalance())).append("\n");
        text.append("Suggested weekly allowance: ")
                .append(money(service.getSuggestedWeeklyAllowance(month))).append("\n");
        text.append("No-spend days this month: ").append(summary.getNoSpendDays()).append("\n\n");
        text.append("Category budgets (based on recorded expenses):\n");
        double totalLimits = 0;
        for (Category category : service.getCategories()) {
            double spent = summary.getExpensesForCategory(category);
            totalLimits += category.getMonthlyBudgetLimit();
            text.append("- ").append(category.getCategoryName())
                    .append(": spent ").append(money(spent))
                    .append(" / limit ").append(money(category.getMonthlyBudgetLimit()))
                    .append("; remaining ").append(money(category.getMonthlyBudgetLimit() - spent))
                    .append("\n");
        }
        text.append("Total category limits: ").append(money(totalLimits));
        dashboardText.setText(text.toString());
        dashboardText.setCaretPosition(0);
    }

    private void refreshCategories(MonthlySummary summary) {
        categoryModel.setRowCount(0);
        for (Category category : service.getCategories()) {
            double spent = summary.getExpensesForCategory(category);
            categoryModel.addRow(new Object[] {
                category.getCategoryName(), category.getDescription(),
                money(category.getMonthlyBudgetLimit()), money(spent),
                money(category.getMonthlyBudgetLimit() - spent)
            });
        }
    }

    private void refreshTransactions() {
        transactionModel.setRowCount(0);
        for (Transaction transaction : service.getTransactions()) {
            String category = transaction.getCategory() == null
                    ? "--" : transaction.getCategory().getCategoryName();
            String reflection = transaction instanceof ExpenseTransaction
                    ? ((ExpenseTransaction) transaction).getReflection().toString() : "--";
            transactionModel.addRow(new Object[] {
                transaction.getDate(), transaction.getTransactionType(),
                transaction.getDescription(), category, reflection, money(transaction.getAmount())
            });
        }
    }

    private void refreshNoSpendDays(YearMonth month) {
        StringBuilder text = new StringBuilder();
        text.append("No-spend days in ").append(month).append(":\n");
        List<LocalDate> days = service.getNoSpendDays(month);
        if (days.isEmpty()) {
            text.append("No days recorded yet.");
        } else {
            for (int i = 0; i < days.size(); i++) {
                text.append(i + 1).append(". ").append(days.get(i)).append("\n");
            }
        }
        noSpendText.setText(text.toString());
    }

    private void refreshReflections(MonthlySummary summary) {
        StringBuilder text = new StringBuilder();
        text.append("Expense reflection for ").append(summary.getPeriod()).append(":\n\n");
        for (SpendingReflection reflection : SpendingReflection.values()) {
            text.append(reflection).append(": ")
                    .append(money(summary.getExpensesForReflection(reflection))).append("\n");
        }
        reflectionText.setText(text.toString());
    }

    private void showCategoryDialog(Category existing) {
        JTextField name = new JTextField(existing == null ? "" : existing.getCategoryName());
        JTextField description = new JTextField(existing == null ? "" : existing.getDescription());
        JTextField limit = new JTextField(existing == null ? "" :
                Double.toString(existing.getMonthlyBudgetLimit()));
        JPanel form = new JPanel(new GridLayout(3, 2, 6, 6));
        form.add(new JLabel("Name:"));
        form.add(name);
        form.add(new JLabel("Description:"));
        form.add(description);
        form.add(new JLabel("Monthly budget limit:"));
        form.add(limit);
        stylePage(form);

        while (JOptionPane.showConfirmDialog(this, form,
                existing == null ? "Add Category" : "Edit Category",
                JOptionPane.OK_CANCEL_OPTION) == JOptionPane.OK_OPTION) {
            try {
                double budget = parsePositiveAmount(limit.getText(), "Budget limit");
                if (existing == null) {
                    if (runChange(() -> service.addCategory(name.getText(),
                            description.getText(), budget))) {
                        return;
                    }
                } else {
                    if (runChange(() -> service.updateCategory(existing.getId(), name.getText(),
                            description.getText(), budget))) {
                        return;
                    }
                }
            } catch (IllegalArgumentException e) {
                showError(e);
            }
        }
    }

    private void showTransactionDialog(Transaction existing) {
        List<Category> categories = service.getCategories();
        JComboBox<String> type = new JComboBox<>(new String[] {"Income", "Expense"});
        JTextField amount = new JTextField(existing == null ? "" :
                Double.toString(existing.getAmount()));
        JTextField date = new JTextField(existing == null
                ? LocalDate.now().toString() : existing.getDate().toString());
        JTextField description = new JTextField(existing == null ? "" : existing.getDescription());
        JComboBox<Category> category = new JComboBox<>(categories.toArray(new Category[0]));
        JComboBox<SpendingReflection> reflection =
                new JComboBox<>(SpendingReflection.values());
        if (existing == null && !categories.isEmpty()) {
            type.setSelectedItem("Expense");
        }
        if (existing != null) {
            type.setSelectedItem(existing.getTransactionType());
            if (existing.getCategory() != null) {
                category.setSelectedItem(existing.getCategory());
            }
            if (existing instanceof ExpenseTransaction) {
                reflection.setSelectedItem(((ExpenseTransaction) existing).getReflection());
            }
        }
        Runnable updateTransactionFields = () -> {
            boolean expense = "Expense".equals(type.getSelectedItem());
            category.setEnabled(expense);
            reflection.setEnabled(expense);
        };
        type.addActionListener(event -> updateTransactionFields.run());
        updateTransactionFields.run();
        JPanel form = new JPanel(new GridLayout(6, 2, 6, 6));
        form.add(new JLabel("Type:"));
        form.add(type);
        form.add(new JLabel("Amount:"));
        form.add(amount);
        form.add(new JLabel("Date (yyyy-MM-dd):"));
        form.add(date);
        form.add(new JLabel("Description:"));
        form.add(description);
        form.add(new JLabel("Category (required for expense):"));
        form.add(category);
        form.add(new JLabel("Expense reflection:"));
        form.add(reflection);
        stylePage(form);

        while (JOptionPane.showConfirmDialog(this, form,
                existing == null ? "Add Transaction" : "Edit Transaction",
                JOptionPane.OK_CANCEL_OPTION) == JOptionPane.OK_OPTION) {
            try {
                double value = parsePositiveAmount(amount.getText(), "Amount");
                LocalDate transactionDate = LocalDate.parse(date.getText().trim());
                Category selectedCategory = (Category) category.getSelectedItem();
                String categoryId = selectedCategory == null ? null : selectedCategory.getId();
                String selectedType = (String) type.getSelectedItem();
                SpendingReflection selectedReflection =
                        (SpendingReflection) reflection.getSelectedItem();
                if (runChange(() -> service.saveTransaction(
                        existing == null ? null : existing.getId(),
                        selectedType, value, transactionDate, description.getText(),
                        categoryId, selectedReflection))) {
                    return;
                }
            } catch (DateTimeParseException e) {
                showError(new IllegalArgumentException("Enter the date as yyyy-MM-dd."));
            } catch (IllegalArgumentException e) {
                showError(e);
            }
        }
    }

    private void deleteSelectedCategory() {
        Category category = selectedCategory();
        if (category == null || !confirm("Delete category " + category.getCategoryName() + "?")) {
            return;
        }
        runChange(() -> service.deleteCategory(category.getId()));
    }

    private void deleteSelectedTransaction(JTable table) {
        Transaction transaction = selectedTransaction(table);
        if (transaction != null && confirm("Delete this transaction?")) {
            runChange(() -> service.deleteTransaction(transaction.getId()));
        }
    }

    private void recordNoSpendDay() {
        String input = JOptionPane.showInputDialog(this,
                "Date without spending (yyyy-MM-dd):", LocalDate.now().toString());
        if (input == null) {
            return;
        }
        try {
            LocalDate date = LocalDate.parse(input.trim());
            runChange(() -> service.recordNoSpendDay(date));
        } catch (DateTimeParseException e) {
            showError(new IllegalArgumentException("Enter the date as yyyy-MM-dd."));
        }
    }

    private void removeNoSpendDay() {
        List<LocalDate> days = service.getNoSpendDays(selectedMonth());
        if (days.isEmpty()) {
            showError(new IllegalArgumentException("There are no recorded days for this month."));
            return;
        }
        LocalDate selected = (LocalDate) JOptionPane.showInputDialog(this,
                "Choose a date to remove:", "Remove No-Spend Day",
                JOptionPane.PLAIN_MESSAGE, null, days.toArray(), days.get(0));
        if (selected != null) {
            runChange(() -> service.removeNoSpendDay(selected));
        }
    }

    private Category selectedCategory() {
        int row = categoryTable.getSelectedRow();
        if (row < 0 || row >= service.getCategories().size()) {
            showError(new IllegalArgumentException("Select a category first."));
            return null;
        }
        return service.getCategories().get(categoryTable.convertRowIndexToModel(row));
    }

    private Transaction selectedTransaction(JTable table) {
        int row = table.getSelectedRow();
        if (row < 0 || row >= service.getTransactions().size()) {
            showError(new IllegalArgumentException("Select a transaction first."));
            return null;
        }
        return service.getTransactions().get(table.convertRowIndexToModel(row));
    }

    private boolean runChange(Change action) {
        try {
            action.run();
            storage.save(service.getData());
            refreshAll();
            return true;
        } catch (Exception e) {
            refreshAll();
            showError(e);
            return false;
        }
    }

    private boolean confirm(String message) {
        return JOptionPane.showConfirmDialog(this, message, "Confirm",
                JOptionPane.YES_NO_OPTION) == JOptionPane.YES_OPTION;
    }

    private void showError(Exception e) {
        JOptionPane.showMessageDialog(this, e.getMessage(),
                "Input or Operation Error", JOptionPane.ERROR_MESSAGE);
    }

    private static double parsePositiveAmount(String text, String label) {
        try {
            double value = Double.parseDouble(text.trim());
            if (!(value > 0) || Double.isInfinite(value)) {
                throw new IllegalArgumentException(label + " must be greater than zero.");
            }
            return value;
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException(label + " must be a valid number.");
        }
    }

    private YearMonth selectedMonth() {
        YearMonth month = (YearMonth) monthSelector.getSelectedItem();
        return month == null ? YearMonth.now() : month;
    }

    private static String money(double value) {
        return String.format(java.util.Locale.US, "%.2f", value);
    }

    private static void addButton(JPanel panel, String label, Runnable action) {
        JButton button = new JButton(label);
        button.addActionListener(event -> action.run());
        panel.add(button);
    }

    private static JTextArea readOnlyArea() {
        JTextArea area = new JTextArea();
        area.setEditable(false);
        area.setLineWrap(true);
        area.setWrapStyleWord(true);
        area.setBorder(BorderFactory.createEmptyBorder(16, 16, 16, 16));
        return area;
    }

    private static DefaultTableModel tableModel(String... columns) {
        return new DefaultTableModel(columns, 0) {
            private static final long serialVersionUID = 1L;

            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
    }

    private interface Change {
        void run() throws Exception;
    }

    private JPanel pagePanel() {
        JPanel panel = new JPanel(new BorderLayout(12, 12));
        panel.setBackground(WARM_IVORY);
        panel.setBorder(BorderFactory.createEmptyBorder(18, 20, 18, 20));
        return panel;
    }

    private JPanel sectionHeader(String title, String subtitle) {
        JPanel header = new JPanel(new GridLayout(2, 1, 0, 3));
        header.setOpaque(false);
        JLabel titleLabel = new JLabel(title);
        titleLabel.setFont(HEADING_FONT);
        titleLabel.setForeground(FOREST_GREEN);
        JLabel subtitleLabel = new JLabel(subtitle);
        subtitleLabel.setFont(BODY_FONT);
        subtitleLabel.setForeground(CHARCOAL);
        header.add(titleLabel);
        header.add(subtitleLabel);
        header.setBorder(BorderFactory.createEmptyBorder(0, 0, 6, 0));
        return header;
    }

    private void stylePage(Container container) {
        for (Component component : container.getComponents()) {
            if (component instanceof JPanel) {
                JPanel childPanel = (JPanel) component;
                if (childPanel.isOpaque()) {
                    childPanel.setBackground(WARM_IVORY);
                }
            }
            if (component instanceof JLabel) {
                JLabel label = (JLabel) component;
                if (label.getFont().getSize() >= HEADING_FONT.getSize()) {
                    label.setFont(HEADING_FONT);
                    label.setForeground(FOREST_GREEN);
                } else {
                    label.setFont(BODY_FONT);
                    label.setForeground(CHARCOAL);
                }
            } else if (component instanceof JTextField
                    || component instanceof JComboBox<?>) {
                component.setFont(BODY_FONT);
                component.setForeground(CHARCOAL);
                component.setBackground(PANEL_WHITE);
                component.setPreferredSize(new Dimension(170, 30));
                if (component instanceof JTextField) {
                    ((JTextField) component).setBorder(BorderFactory.createCompoundBorder(
                            new LineBorder(BORDER_COLOR, 1),
                            BorderFactory.createEmptyBorder(4, 7, 4, 7)));
                }
            } else if (component instanceof JTextArea) {
                component.setFont(BODY_FONT);
                component.setForeground(CHARCOAL);
                component.setBackground(PANEL_WHITE);
            } else if (component instanceof JButton) {
                styleButton((JButton) component);
            } else if (component instanceof JScrollPane) {
                JScrollPane scroll = (JScrollPane) component;
                scroll.setBorder(new LineBorder(BORDER_COLOR, 1));
                scroll.getViewport().setBackground(PANEL_WHITE);
                Component view = scroll.getViewport().getView();
                if (view instanceof JTable) {
                    styleTable((JTable) view);
                } else if (view instanceof Container) {
                    stylePage((Container) view);
                }
            }
            if (component instanceof Container) {
                stylePage((Container) component);
            }
        }
    }

    private void styleTable(JTable table) {
        table.setFont(BODY_FONT);
        table.setForeground(CHARCOAL);
        table.setBackground(PANEL_WHITE);
        table.setSelectionBackground(SAGE_GREEN);
        table.setSelectionForeground(FOREST_GREEN);
        table.setGridColor(BORDER_COLOR);
        table.setRowHeight(28);
        table.setFillsViewportHeight(true);
        table.setShowVerticalLines(false);
        table.setIntercellSpacing(new Dimension(1, 1));
        table.getTableHeader().setFont(BODY_FONT.deriveFont(Font.BOLD));
        table.getTableHeader().setForeground(FOREST_GREEN);
        table.getTableHeader().setBackground(SAGE_GREEN);
        table.getTableHeader().setPreferredSize(new Dimension(0, 32));
    }

    private void styleButton(JButton button) {
        String label = button.getText();
        Color background = FOREST_GREEN;
        if (label != null && label.startsWith("Delete")) {
            background = EXPENSE_RED;
        } else if ("Remove Date".equals(label)) {
            background = WARNING_AMBER;
        } else if ("Edit Selected".equals(label)) {
            background = INFORMATION_BLUE;
        } else if ("Save Profile".equals(label)) {
            background = SUCCESS_GREEN;
        } else if ("Record No-Spend Day".equals(label)) {
            background = MUTED_GOLD;
        }
        button.setFont(BODY_FONT.deriveFont(Font.BOLD));
        button.setForeground(Color.WHITE);
        button.setBackground(background);
        button.setOpaque(true);
        button.setFocusPainted(false);
        button.setBorder(BorderFactory.createCompoundBorder(
                new LineBorder(background.darker(), 1),
                BorderFactory.createEmptyBorder(7, 12, 7, 12)));
    }

    private void updateTabColors(JTabbedPane tabs, int selectedIndex) {
        for (int i = 0; i < tabs.getTabCount(); i++) {
            boolean selected = i == selectedIndex;
            tabs.setBackgroundAt(i, selected ? SAGE_GREEN : FOREST_GREEN);
            tabs.setForegroundAt(i, selected ? FOREST_GREEN : WARM_IVORY);
        }
    }
}
