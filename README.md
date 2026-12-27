# Expense Tracker

A Java desktop ledger for personal spending in INR. The initial implementation was generated with Codex as a Java learning project.

## Try it

1. Add Lunch for 120.50 under Food and Bus for 30 under Travel in the same month.
2. The total should be 150.50. Filter by Food to see 120.50. Reset filters.
3. Change Bus to 25.00. Close and reopen. The total should be 145.50.
4. Search for Lunch and delete that row. Clear the search to see the remaining 25.00.

## Follow the code

Read ExpenseTracker.java in this order.

- Entry.parse checks dates and positive amounts. BigDecimal preserves exact decimal currency values.
- edit builds a candidate list. commit sorts it by date and saves before changing the displayed state.
- save replaces expenses.tsv using a temporary file. A file lock prevents two instances in the same folder from overwriting each other.
- refresh filters records and adds amounts by category using TreeMap.merge. The visible list maps filtered rows to the original entries.

The ledger is a local plain-text file in the working directory. Run.cmd uses this folder. Keep the ledger private when sharing your source. The app is intended for a small personal ledger.

## First change to make yourself

Add a Transport or Books category in TYPES. Rebuild and confirm it appears in both the entry form and the filter. Then try adding a monthly budget and showing the remaining amount.

## Run and edit

Use Java 17 or newer. On Windows, run Build.cmd with a JDK installed, then double-click Run.cmd. From a terminal in this folder run:

    java -jar ExpenseTracker.jar

To change the code, open the Java files in your editor. Close the app, run Build.cmd with a JDK installed, then run Run.cmd again. The equivalent commands are:

    javac --release 17 -d build ExpenseTracker.java Ui.java
    jar --create --file ExpenseTracker.jar --main-class ExpenseTracker -C build .

Ui.java contains the shared Swing styling. All calculations run locally.

