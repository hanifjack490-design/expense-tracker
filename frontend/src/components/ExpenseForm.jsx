import { useEffect, useState, useRef } from "react";
import "../styles/ExpenseForm.css";

const money = new Intl.NumberFormat("en-IN", {
  style: "currency",
  currency: "INR",
});

export default function ExpenseForm({
  token,
  expense,
  wallets,
  onClose,
  onSaved,
  onExpired,
}) {
  const dialog = useRef(null);
  const [categories, setCategories] = useState([]);
  const [categoryId, setCategoryId] = useState(
    String(expense?.categoryId ?? ""),
  );
  const [walletId, setWalletId] = useState(String(expense?.walletId ?? ""));
  const [amount, setAmount] = useState(String(expense?.amount ?? ""));
  const [description, setDescription] = useState(expense?.description ?? "");
  const [expenseDate, setExpenseDate] = useState(expense?.expenseDate ?? "");
  const [error, setError] = useState("");
  const [saving, setSaving] = useState(false);

  useEffect(() => {
    const element = dialog.current;
    element.showModal();
    const controller = new AbortController();
    async function load() {
      try {
        const response = await fetch("/api/categories", {
          signal: controller.signal,
        });
        if (!response.ok) throw new Error();
        setCategories(await response.json());
      } catch {
        if (!controller.signal.aborted)
          setError("Could not load categories. Close and reopen this form.");
      }
    }
    load();
    return () => {
      controller.abort();
      element.close();
    };
  }, []);

  const active = (wallets || []).filter((w) => w.status === "ACTIVE");
  const selected = active.find((w) => String(w.id) === walletId);
  // When editing in the same wallet, the previous cost is already deducted.
  const alreadySpent =
    selected && selected.id === expense?.walletId ? expense.amount : 0;
  const available = selected
    ? Math.round(selected.remainingBalance * 100) +
      Math.round(alreadySpent * 100)
    : 0;
  const after = available - Math.round(Number(amount) * 100);
  const unavailable = Boolean(
    expense?.walletId && !active.some((w) => w.id === expense.walletId),
  );

  async function submit(event) {
    event.preventDefault();
    if (saving || unavailable) return;
    if (walletId && !selected) return setError("Select an active wallet.");
    if (selected && after < 0) return setError("Insufficient wallet balance.");
    setSaving(true);
    setError("");
    try {
      const response = await fetch(
        expense ? "/api/expenses/" + expense.id : "/api/expenses",
        {
          method: expense ? "PUT" : "POST",
          headers: {
            "Content-Type": "application/json",
            Authorization: `Bearer ${token}`,
          },
          body: JSON.stringify({
            categoryId: Number(categoryId),
            walletId: walletId ? Number(walletId) : null,
            amount: Number(amount),
            description: description.trim(),
            expenseDate,
          }),
        },
      );
      if (response.status === 401) return onExpired();
      if (!response.ok) {
        const data = await response.json().catch(() => ({}));
        setError(
          Object.values(data.fieldErrors || {}).join(" ") ||
            data.message ||
            "Could not save expense. Refresh your wallet balance.",
        );
        return;
      }
      onSaved();
    } catch {
      setError(
        "Could not confirm the save. Check your expense list before retrying.",
      );
    } finally {
      setSaving(false);
    }
  }

  return (
    <dialog
      className="ws-dialog"
      ref={dialog}
      aria-labelledby="expense-title"
      onCancel={(event) => {
        event.preventDefault();
        if (!saving) onClose();
      }}
    >
      <h2 id="expense-title">{expense ? "Edit Expense" : "Add Expense"}</h2>
      <form onSubmit={submit}>
        <label>
          Category
          <select
            required
            value={categoryId}
            onChange={(e) => setCategoryId(e.target.value)}
          >
            <option value="">Select category</option>
            {categories.map((c) => (
              <option key={c.id} value={c.id}>
                {c.name}
              </option>
            ))}
          </select>
        </label>
        <label>
          Wallet (optional)
          <select
            value={walletId}
            disabled={!wallets || unavailable}
            onChange={(e) => {
              setWalletId(e.target.value);
              setError("");
            }}
          >
            <option value="">Personal expense · No wallet</option>
            {unavailable && (
              <option value={walletId}>
                {expense.walletName} (unavailable)
              </option>
            )}
            {active.map((w) => (
              <option key={w.id} value={w.id}>
                {w.name} · {money.format(w.remainingBalance)}
              </option>
            ))}
          </select>
        </label>
        {!wallets && (
          <small>
            Wallets unavailable. Close and refresh to load balances.
          </small>
        )}
        {wallets && unavailable && (
          <small>This wallet is closed or unavailable.</small>
        )}
        <label>
          Amount (₹)
          <input
            type="number"
            min="0.01"
            step="0.01"
            max="99999999.99"
            required
            placeholder="0.00"
            value={amount}
            onChange={(e) => {
              setAmount(e.target.value);
              setError("");
            }}
          />
        </label>
        {selected && (
          <small
            aria-live="polite"
            className={after < 0 ? "ws-error" : "ws-notice"}
          >
            {after < 0
              ? "Over budget by " + money.format(-after / 100)
              : "Balance after saving · " + money.format(after / 100)}
          </small>
        )}
        <label>
          Description
          <input
            type="text"
            value={description}
            maxLength={255}
            placeholder="What did you spend on?"
            onChange={(e) => setDescription(e.target.value)}
          />
        </label>
        <label>
          Expense Date
          <input
            type="date"
            value={expenseDate}
            required
            onChange={(e) => setExpenseDate(e.target.value)}
          />
        </label>
        {error && (
          <p className="ws-error" role="alert">
            {error}
          </p>
        )}
        <div className="ws-actions">
          <button type="button" disabled={saving} onClick={onClose}>
            Cancel
          </button>
          <button
            className="ws-main"
            type="submit"
            disabled={
              saving ||
              unavailable ||
              !categories.length ||
              Boolean(selected && after < 0)
            }
          >
            {saving ? "Saving…" : expense ? "Update Expense" : "Save Expense"}
          </button>
        </div>
      </form>
    </dialog>
  );
}
