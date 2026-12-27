import java.awt.*;
import java.io.*;
import java.math.BigDecimal;
import java.nio.channels.*;
import java.nio.file.*;
import java.time.*;
import java.time.format.DateTimeParseException;
import java.util.*;
import java.util.List;
import javax.swing.*;
import javax.swing.table.DefaultTableModel;

public class ExpenseTracker extends JPanel {
    static final String[] TYPES = {"Food", "Travel", "Rent", "Study", "Shopping", "Health", "Other"};
    record Entry(LocalDate date, String type, String note, BigDecimal amount) {
        static Entry parse(String date, String type, String note, String money) {
            if (!List.of(TYPES).contains(type) || note.isBlank() || note.chars().anyMatch(Character::isISOControl))
                throw new IllegalArgumentException("Choose a category and enter a short, single-line description.");
            if (!money.matches("[0-9]{1,10}([.][0-9]{1,2})?") || new BigDecimal(money).signum() <= 0)
                throw new IllegalArgumentException("Enter a positive amount with up to two decimal places.");
            try {
                return new Entry(LocalDate.parse(date), type, note.strip(), new BigDecimal(money).setScale(2));
            } catch (DateTimeParseException e) {
                throw new IllegalArgumentException("Enter a valid date in YYYY-MM-DD format.");
            }
        }

        String line() {
            return String.join("\t", date.toString(), type, note, amount.toPlainString());
        }
    }

    static List<Entry> load(Path file) throws IOException {
        List<Entry> result = new ArrayList<>();
        if (Files.notExists(file)) return result;
        for (String line : Files.readAllLines(file)) {
            String[] parts = line.split("\t", -1);
            if (parts.length != 4) throw new IOException("Invalid row in " + file);
            result.add(Entry.parse(parts[0], parts[1], parts[2], parts[3]));
        }
        return result;
    }

    static void save(Path file, List<Entry> entries) throws IOException {
        Path temp = Files.createTempFile(file.toAbsolutePath().getParent(), "ledger", ".tmp");
        try {
            Files.write(temp, entries.stream().map(Entry::line).toList());
            Files.move(temp, file, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
        } finally {
            Files.deleteIfExists(temp);
        }
    }

    final Path file;
    final FileChannel lockChannel;
    List<Entry> entries;
    final List<Integer> visible = new ArrayList<>();
    YearMonth month = YearMonth.now();
    final JLabel period = Ui.label("", 18, Ui.INK);
    final JLabel total = Ui.label("", 21, Ui.GREEN);
    final JLabel breakdown = Ui.label("", 13, Ui.INK);
    final JTextField search = new JTextField(14);
    final JComboBox<String> category = new JComboBox<>(TYPES);
    final DefaultTableModel model = Ui.readOnly("Date", "Category", "Description", "Amount (INR)");
    final JTable table = Ui.table(model);

    ExpenseTracker(Path file) {
        super(new BorderLayout(0, 12));
        this.file = file;
        try {
            lockChannel = FileChannel.open(file.resolveSibling("ledger.lock"), StandardOpenOption.CREATE, StandardOpenOption.WRITE);
            if (lockChannel.tryLock() == null) throw new IllegalStateException("Expense Tracker is already running.");
            entries = load(file);
        } catch (IOException ex) {
            throw new IllegalStateException("Cannot open the ledger. " + ex.getMessage());
        }
        category.insertItemAt("All categories", 0);
        category.setSelectedIndex(0);
        category.addActionListener(e -> refresh());
        search.getDocument().addDocumentListener(new javax.swing.event.DocumentListener() {
            public void insertUpdate(javax.swing.event.DocumentEvent e) { refresh(); }
            public void removeUpdate(javax.swing.event.DocumentEvent e) { refresh(); }
            public void changedUpdate(javax.swing.event.DocumentEvent e) { refresh(); }
        });
        add(Ui.stack(
            Ui.row(Ui.label("Expense tracker", 25, Ui.INK), Ui.button("+ Add expense", () -> edit(-1)),
                Ui.button("Edit", () -> edit(selected())), Ui.button("Delete", this::removeSelected)),
            Ui.row(Ui.button("<", () -> changeMonth(-1)), period, Ui.button(">", () -> changeMonth(1)),
                category, new JLabel("Search"), search, Ui.button("Reset filters", this::reset)),
            Ui.row(total)), BorderLayout.NORTH);
        table.getColumnModel().getColumn(2).setPreferredWidth(330);
        add(new JScrollPane(table));
        add(Ui.stack(Ui.row(breakdown), Ui.row(new JLabel("Saved locally in " + file))), BorderLayout.SOUTH);
        refresh();
    }

    void changeMonth(int offset) {
        month = month.plusMonths(offset);
        refresh();
    }

    void reset() {
        category.setSelectedIndex(0);
        search.setText("");
        refresh();
    }

    void refresh() {
        period.setText(month.toString());
        model.setRowCount(0);
        visible.clear();
        Map<String, BigDecimal> sums = new TreeMap<>();
        String query = search.getText().strip().toLowerCase(Locale.ROOT);
        for (int i = 0; i < entries.size(); i++) {
            Entry item = entries.get(i);
            if (!YearMonth.from(item.date()).equals(month)) continue;
            if (category.getSelectedIndex() > 0 && !item.type().equals(category.getSelectedItem())) continue;
            if (!item.note().toLowerCase(Locale.ROOT).contains(query)) continue;
            visible.add(i);
            model.addRow(new Object[]{item.date(), item.type(), item.note(), item.amount()});
            sums.merge(item.type(), item.amount(), BigDecimal::add);
        }
        BigDecimal sum = sums.values().stream().reduce(BigDecimal.ZERO, BigDecimal::add);
        total.setText("Showing " + visible.size() + " expenses    /    INR " + sum.setScale(2));
        StringJoiner summary = new StringJoiner("     |     ");
        sums.forEach((name, value) -> summary.add(name + "  " + value));
        breakdown.setText(sums.isEmpty() ? "No matches. Add an expense or change the month or filters." : summary.toString());
        breakdown.setToolTipText(breakdown.getText());
    }

    int selected() {
        if (table.getSelectedRow() < 0) throw new IllegalArgumentException("Select an expense first.");
        return visible.get(table.getSelectedRow());
    }

    void commit(List<Entry> updated) {
        updated.sort(Comparator.comparing(Entry::date).reversed());
        try {
            save(file, updated);
            entries = updated;
        } catch (IOException ex) {
            throw new IllegalStateException("Save failed. " + ex.getMessage());
        }
    }

    void removeSelected() {
        int index = selected();
        if (JOptionPane.showConfirmDialog(this, "Delete this expense?", "Delete", JOptionPane.YES_NO_OPTION) != 0) return;
        List<Entry> updated = new ArrayList<>(entries);
        updated.remove(index);
        commit(updated);
        refresh();
    }

    void edit(int index) {
        LocalDate defaultDate = month.equals(YearMonth.now()) ? LocalDate.now() : month.atDay(1);
        JTextField date = new JTextField(defaultDate.toString(), 20);
        JComboBox<String> type = new JComboBox<>(TYPES);
        JTextField note = new JTextField(20);
        JTextField money = new JTextField(20);
        if (index >= 0) {
            Entry old = entries.get(index);
            date.setText(old.date().toString());
            type.setSelectedItem(old.type());
            note.setText(old.note());
            money.setText(old.amount().toPlainString());
        }
        Object[] fields = {"Date (YYYY-MM-DD)", date, "Category", type, "Description", note, "Amount (INR)", money};
        while (JOptionPane.showConfirmDialog(this, fields, "Expense", JOptionPane.OK_CANCEL_OPTION) == 0) {
            try {
                Entry item = Entry.parse(date.getText().strip(), (String) type.getSelectedItem(), note.getText(), money.getText().strip());
                List<Entry> updated = new ArrayList<>(entries);
                if (index < 0) updated.add(item);
                else updated.set(index, item);
                commit(updated);
                month = YearMonth.from(item.date());
                reset();
                return;
            } catch (IllegalArgumentException ex) {
                JOptionPane.showMessageDialog(this, ex.getMessage());
            }
        }
    }

    public static void main(String[] args) {
        Ui.launch("Expense Tracker", () -> new ExpenseTracker(Path.of("expenses.tsv").toAbsolutePath()));
    }
}
