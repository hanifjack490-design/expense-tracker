import { useState, useEffect } from "react";
import "../styles/Dashboard.css";
import ExpenseForm from "../components/ExpenseForm";
import DeleteConfirm from "../components/DeleteConfirm";
import ExpenseCharts from "../components/ExpenseCharts";
import WalletSection from "../components/WalletSection";
import ExpenseFilters from "../components/ExpenseFilters";

const PAGE_SIZE = 5;

function filterExpenses(rows, categoryId) {
  // Date filtering happens on the server. Apply the category before paging.
  const matches = rows.filter(
    (row) => !categoryId || String(row.categoryId) === String(categoryId),
  );
  matches.sort(
    (a, b) => b.expenseDate.localeCompare(a.expenseDate) || b.id - a.id,
  );

  // Sum integer paise across all matching pages.
  const paise = matches.reduce(
    (sum, row) => sum + Math.round(Number(row.amount) * 100),
    0,
  );
  return {
    matches,
    summary: { totalExpenses: paise / 100, expenseCount: matches.length },
  };
}

function Dashboard({ session, onLogout }) {
  const [summary, setSummary] = useState({
    totalExpenses: 0,
    expenseCount: 0,
  });

  const [rows, setRows] = useState([]);
  const [filters, setFilters] = useState({
    categoryId: "",
    startDate: "",
    endDate: "",
  });
  const [page, setPage] = useState(0);
  const [totalPages, setTotalPages] = useState(0);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState("");
  const [expired, setExpired] = useState(false);

  // Add and Edit expense states.
  const [showExpenseForm, setShowExpenseForm] = useState(false);
  const [editingExpense, setEditingExpense] = useState(null);
  const [refreshKey, setRefreshKey] = useState(0);

  // Store the expense selected for deletion.
  const [deletingExpense, setDeletingExpense] = useState(null);

  const token = session.accessToken;
  const [walletData, setWalletData] = useState(null);
  const wallets = walletData?.key === refreshKey ? walletData.items : null;
  const lockedIds = new Set(
    (wallets || [])
      .filter((wallet) => wallet.status === "CLOSED")
      .map((wallet) => wallet.id),
  );

  const filtered = Boolean(filters.categoryId || filters.startDate);
  // Filter endpoints return arrays. Only the unfiltered API returns a Page.
  const serverPage = filtered ? null : page;
  const expenses = filtered
    ? rows.slice(page * PAGE_SIZE, (page + 1) * PAGE_SIZE)
    : rows;

  function handleApplyFilters(nextFilters) {
    setPage(0);
    setFilters(nextFilters);
  }

  // Load dashboard data from Spring Boot.
  useEffect(() => {
    const controller = new AbortController();

    async function fetchDashboard() {
      setLoading(true);
      setError("");

      try {
        const headers = {
          Authorization: `Bearer ${token}`,
        };

        const options = { headers, signal: controller.signal };

        if (serverPage === null) {
          const { categoryId, startDate, endDate } = filters;
          const query = new URLSearchParams({ startDate, endDate });
          const url = startDate
            ? `/api/expenses/date-range?${query}`
            : `/api/expenses/category/${encodeURIComponent(categoryId)}`;

          const response = await fetch(url, options);
          if (controller.signal.aborted) return;
          if (response.status === 401) {
            setExpired(true);
            return;
          }
          if (!response.ok)
            throw new Error("Unable to load filtered expenses.");

          const data = await response.json();
          if (controller.signal.aborted) return;
          const result = filterExpenses(data, categoryId);
          const pages = Math.ceil(result.matches.length / PAGE_SIZE);
          setRows(result.matches);
          setSummary(result.summary);
          setTotalPages(pages);
          // Editing or deleting may remove the last match on this page.
          setPage((current) => Math.min(current, Math.max(0, pages - 1)));
          return;
        }

        const [summaryResponse, expenseResponse] = await Promise.all([
          fetch("/api/expenses/summary", options),
          fetch(`/api/expenses?page=${serverPage}&size=${PAGE_SIZE}`, options),
        ]);

        if (controller.signal.aborted) return;
        if (summaryResponse.status === 401 || expenseResponse.status === 401) {
          setExpired(true);
          return;
        }
        if (!summaryResponse.ok || !expenseResponse.ok) {
          throw new Error("Unable to load dashboard.");
        }

        const [summaryData, expenseData] = await Promise.all([
          summaryResponse.json(),
          expenseResponse.json(),
        ]);
        if (controller.signal.aborted) return;
        setSummary(summaryData);
        setRows(expenseData.content);
        setTotalPages(expenseData.totalPages);
        if (serverPage > 0 && serverPage >= expenseData.totalPages) {
          setPage(Math.max(0, expenseData.totalPages - 1));
        }
      } catch (err) {
        if (!controller.signal.aborted && err.name !== "AbortError") {
          setError(err.message);
        }
      } finally {
        if (!controller.signal.aborted) {
          setLoading(false);
        }
      }
    }

    fetchDashboard();

    return () => controller.abort();
  }, [token, serverPage, filters, refreshKey]);

  // Indian currency formatting.
  function formatCurrency(amount) {
    return new Intl.NumberFormat("en-IN", {
      style: "currency",
      currency: "INR",
    }).format(amount);
  }

  // Open Add Expense form.
  function handleAddExpense() {
    setEditingExpense(null);
    setShowExpenseForm(true);
  }

  // Open Edit Expense form.
  function handleEditExpense(expense) {
    setEditingExpense(expense);
    setShowExpenseForm(true);
  }

  // Close expense form.
  function handleCloseForm() {
    setShowExpenseForm(false);
    setEditingExpense(null);
  }

  // Refresh after creating or updating.
  function handleExpenseSaved() {
    if (!editingExpense) {
      setPage(0);
    }

    handleCloseForm();
    setRefreshKey((previous) => previous + 1);
  }

  // Open delete confirmation popup.
  function handleDeleteExpense(expense) {
    setDeletingExpense(expense);
  }

  // Refresh dashboard after successful deletion.
  function handleExpenseDeleted() {
    setDeletingExpense(null);

    // Go back if the last item on a page was deleted.
    if (expenses.length === 1 && page > 0) {
      setPage((previous) => previous - 1);
    }

    setRefreshKey((previous) => previous + 1);
  }

  // Handle expired JWT.
  if (expired) {
    return (
      <main className="login-container">
        <section className="login-card">
          <h1>Session expired</h1>

          <p>Please sign in again.</p>

          <button className="login-button" onClick={onLogout}>
            Sign in
          </button>
        </section>
      </main>
    );
  }

  return (
    <div className="dashboard">
      {/* Add and Edit Expense popup */}
      {showExpenseForm && (
        <ExpenseForm
          key={editingExpense?.id ?? "new"}
          token={token}
          expense={editingExpense}
          wallets={wallets}
          onClose={handleCloseForm}
          onSaved={handleExpenseSaved}
          onExpired={() => {
            handleCloseForm();
            setExpired(true);
          }}
        />
      )}

      {/* Delete confirmation popup */}
      {deletingExpense && (
        <DeleteConfirm
          expense={deletingExpense}
          token={token}
          onClose={() => setDeletingExpense(null)}
          onDeleted={handleExpenseDeleted}
          onExpired={() => {
            setDeletingExpense(null);
            setExpired(true);
          }}
        />
      )}

      {/* Navigation header */}
      <header className="dashboard-header">
        <div className="dashboard-brand">
          <span className="brand-icon">₹</span>
          <span>Expense Tracker</span>
        </div>

        <button className="logout-btn" onClick={onLogout}>
          Logout
        </button>
      </header>

      <main className="dashboard-content">
        {/* Welcome section */}
        <div className="welcome-section">
          <h1>Welcome, {session.user.name}!</h1>

          <p>Here's your financial overview.</p>

          <button
            className="add-expense-btn"
            style={{ marginTop: "20px" }}
            onClick={handleAddExpense}
          >
            + Add Expense
          </button>
        </div>

        <WalletSection
          key={refreshKey}
          token={token}
          wallets={wallets}
          refreshKey={refreshKey}
          setWalletData={setWalletData}
          setExpired={setExpired}
        />

        <ExpenseFilters onApply={handleApplyFilters} loading={loading} />

        {/* Error message */}
        {error && (
          <p className="error-message" role="alert">
            {error}
          </p>
        )}

        {!error && (
          <>
            {/* Summary cards */}
            <section className="summary-grid">
              <div className="summary-card balance-card">
                <p>Total Expenses</p>

                <h2>
                  {loading ? "..." : formatCurrency(summary.totalExpenses)}
                </h2>

                <span>
                  {filtered ? "Matching expenses" : "All-time spending"}
                </span>
              </div>

              <div className="summary-card">
                <p>Total Transactions</p>

                <h2>{loading ? "..." : summary.expenseCount}</h2>

                <span>Recorded expenses</span>
              </div>

              <div className="summary-card">
                <p>Average Expense</p>

                <h2>
                  {loading
                    ? "..."
                    : formatCurrency(
                        summary.expenseCount > 0
                          ? summary.totalExpenses / summary.expenseCount
                          : 0,
                      )}
                </h2>

                <span>Per transaction</span>
              </div>
            </section>

            <ExpenseCharts
              key={refreshKey}
              token={token}
              filteredRows={filtered ? rows : null}
              loading={loading}
              setExpired={setExpired}
            />

            {/* Expense table */}
            <section className="expense-section">
              <div className="expense-heading">
                <h2>{filtered ? "Filtered Expenses" : "Recent Expenses"}</h2>
              </div>

              {loading ? (
                <p className="empty-message">Loading expenses...</p>
              ) : expenses.length === 0 ? (
                <p className="empty-message">
                  {filtered
                    ? "No matching expenses. Try Reset."
                    : "No expenses found."}
                </p>
              ) : (
                <div className="table-container">
                  <table className="expense-table">
                    <thead>
                      <tr>
                        <th>Description</th>
                        <th>Category</th>
                        <th>Date</th>
                        <th>Amount</th>
                        <th>Actions</th>
                      </tr>
                    </thead>

                    <tbody>
                      {expenses.map((expense) => (
                        <tr key={expense.id}>
                          <td>
                            {expense.description || "—"}
                            {expense.walletName && (
                              <small className="ws-source">
                                {expense.walletName}
                              </small>
                            )}
                          </td>

                          <td>
                            <span className="category-badge">
                              {expense.categoryName}
                            </span>
                          </td>

                          <td>{expense.expenseDate}</td>

                          <td className="expense-amount">
                            {formatCurrency(expense.amount)}
                          </td>

                          <td>
                            {lockedIds.has(expense.walletId) ? (
                              <small className="ws-source">Wallet closed</small>
                            ) : (
                              <>
                                <button
                                  type="button"
                                  className="edit-btn"
                                  onClick={() => handleEditExpense(expense)}
                                >
                                  Edit
                                </button>

                                <button
                                  type="button"
                                  className="delete-btn"
                                  onClick={() => handleDeleteExpense(expense)}
                                >
                                  Delete
                                </button>
                              </>
                            )}
                          </td>
                        </tr>
                      ))}
                    </tbody>
                  </table>
                </div>
              )}

              {/* Pagination */}
              {totalPages > 1 && (
                <div className="pagination">
                  <button
                    disabled={page === 0 || loading}
                    onClick={() => setPage(page - 1)}
                  >
                    Previous
                  </button>

                  <span>
                    Page {page + 1} of {totalPages}
                  </span>

                  <button
                    disabled={page >= totalPages - 1 || loading}
                    onClick={() => setPage(page + 1)}
                  >
                    Next
                  </button>
                </div>
              )}
            </section>
          </>
        )}
      </main>
    </div>
  );
}

export default Dashboard;
