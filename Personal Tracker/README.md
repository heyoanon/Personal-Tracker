# Personal Tracker

Personal Tracker is a Java Swing application for recording income, expenses,
categories, budgets, no-spend days, and expense reflections.

## Requirements

- JDK 8 or later
- A graphical desktop for the Swing application

## Compile and run

From this directory in PowerShell:

```powershell
New-Item -ItemType Directory -Force Class | Out-Null
javac -Xlint:all -d Class *.java
java -cp Class PersonalTracker
```

## Run the self-tests

```powershell
java -cp Class PersonalTrackerTests
```

The tests cover amount validation, category and transaction operations,
monthly calculations, no-spend tracking, persistence, and GUI tab navigation.

## Saved data

The application saves data locally in
`%USERPROFILE%\.personal-tracker\tracker-data.ser` on Windows. The file is
created when the first change is saved.

## Main sections

- **Dashboard:** monthly totals, category budget usage, no-spend count, and
  suggested weekly allowance.
- **Transactions:** add, edit, and delete income and expense entries.
- **Categories:** add, edit, and delete category budgets.
- **No-Spend Days:** record and remove days without expenses.
- **Spending Reflection:** review Necessary, Optional, and Impulse expense totals.
- **Profile:** update the displayed name and optional email.
