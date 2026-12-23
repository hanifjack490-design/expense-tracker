# Expense Tracker

Track everyday spending and manage separate budgets for a month or a trip. A single account can manage several wallets and record expenses without a wallet. The dashboard shows how much is left in each wallet and where the money went.

**Java 17 · Spring Boot · Spring Security · Spring Data JPA · MySQL · React · Vite · Recharts**

## How a wallet works

A trip organizer can record the group's initial contribution, add funds as people pay in, and assign each purchase to the trip wallet.

| Activity | Change | Remaining balance |
| --- | ---: | ---: |
| Open the Ooty trip wallet | +₹10,000 | ₹10,000 |
| Record another contribution | +₹5,000 | ₹15,000 |
| Pay for accommodation | −₹8,500 | ₹6,500 |

The wallet now shows **57% used**. Entering a ₹7,000 expense triggers a ₹500 over-budget warning. Editing or deleting a linked expense updates the balance.

## Features

- Register and sign in with a 15-minute JWT access token. The backend stores BCrypt password hashes.
- Create, edit and delete expenses. Browse paginated results or filter by category and date range.
- Compare category shares and monthly spending. Totals, transaction counts and averages follow the active filters.
- Create wallets, add funds with dated notes, preview the balance before saving an expense and close completed wallets.
- Review expenses in a desktop table or mobile cards.

## Design

React sends requests to the Spring Boot REST API. Controllers validate request data, services apply ownership and spending rules, and Spring Data JPA repositories persist records in MySQL.

- **Ownership** — The authenticated user determines whose expenses can be accessed. A composite foreign key on `expenses(wallet_id, user_id)` ensures that a linked wallet belongs to the same user.
- **Money** — Java uses `BigDecimal` and MySQL uses `DECIMAL`. The remaining balance equals the opening balance plus deposits minus linked expenses.
- **Reporting** — Date and category filters affect spending reports. Wallet balances include all dates.

## Run locally on Windows

Install Git, JDK 17, MySQL 8.4 and a Node.js version compatible with the project's Vite release. The repository includes the Maven wrapper. Run the commands in PowerShell.

### 1. Clone the repository

```powershell
git clone https://github.com/hanifjack490-design/expense-tracker.git
Set-Location expense-tracker
```

### 2. Prepare MySQL

On a **fresh installation**, open [schema.sql](./schema.sql) in MySQL Workbench and execute it once. It creates the `expense_tracker` database, five tables and six starter categories. If you already have the working database, skip this step. Hibernate is set to `ddl-auto=none`, so it will not create or migrate tables.

The local configuration expects MySQL at `localhost:3306` and defaults to the `root` account. To use a dedicated account with access to the database, set `$env:SPRING_DATASOURCE_USERNAME` to its username before starting the backend.

### 3. Start the API

From the project root, enter your MySQL password when prompted. The following commands generate a temporary signing key for local development.

```powershell
$dbPassword = Read-Host "MySQL password" -AsSecureString
$env:DB_PASSWORD = [System.Net.NetworkCredential]::new("", $dbPassword).Password
$key = New-Object byte[] 32
$rng = [System.Security.Cryptography.RandomNumberGenerator]::Create()
try { $rng.GetBytes($key) } finally { $rng.Dispose() }
$env:JWT_SECRET = [Convert]::ToBase64String($key)
.\mvnw.cmd spring-boot:run
```

Keep this terminal open. The API listens on port 8080. A new signing key invalidates previous tokens. Keep secrets out of Git and use a stable, securely stored key for deployment.

### 4. Start the frontend

Open a second PowerShell terminal in the project root.

```powershell
Set-Location frontend
npm.cmd ci
npm.cmd run dev
```

Open the local URL printed by Vite, usually [http://localhost:5173](http://localhost:5173). Register an account and sign in.

## Verify the setup

Create a wallet with ₹6,000 and add ₹2,000. Save a ₹500 expense against that wallet and check for ₹7,500 remaining. Edit the expense to ₹750 and expect ₹7,250. Delete that expense and confirm that the balance returns to ₹8,000.

### Backend tests and packaging

Use a disposable MySQL database with the same schema for integration tests. In the backend terminal, stop the server with Ctrl+C and keep the environment variables set. To use a separate test database named `expense_tracker_test`, open a copy of the SQL script in Workbench. Change the database name in both the `CREATE DATABASE` and `USE` statements to `expense_tracker_test`, then execute that copy once.

```powershell
$env:SPRING_DATASOURCE_URL = "jdbc:mysql://localhost:3306/expense_tracker_test"
try { .\mvnw.cmd clean verify } finally { Remove-Item Env:SPRING_DATASOURCE_URL }
```

The Maven build writes the executable Spring Boot JAR to `target/`. The test suite covers HTTP security, JWT expiration, password encoding and expense ownership. The wallet walkthrough above is a manual check.

### Frontend checks

From the frontend directory, stop Vite with Ctrl+C and run both checks.

```powershell
npm.cmd run lint
npm.cmd run build
```

Vite writes the frontend build to `frontend/dist/`.

## Author

[Hanif Yasar](https://github.com/hanifjack490-design)
