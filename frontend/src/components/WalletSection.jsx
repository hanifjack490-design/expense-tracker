import { useEffect, useRef, useState } from "react";
import "../styles/WalletSection.css";

const money = new Intl.NumberFormat("en-IN", {
  style: "currency",
  currency: "INR",
});
const format = (value) => money.format(value);

function today() {
  const now = new Date();
  return [
    now.getFullYear(),
    String(now.getMonth() + 1).padStart(2, "0"),
    String(now.getDate()).padStart(2, "0"),
  ].join("-");
}

function WalletDialog({ action, token, onCancel, onSuccess, setExpired }) {
  const dialog = useRef(null);
  const [saving, setSaving] = useState(false);
  const [error, setError] = useState("");
  const { kind, wallet } = action;
  const create = kind === "create";
  const close = kind === "close";
  const title = create ? "Create wallet" : close ? "Close wallet" : "Add funds";

  useEffect(() => {
    const element = dialog.current;
    element.showModal();
    return () => element.close();
  }, []);

  async function submit(event) {
    event.preventDefault();
    if (saving) return;
    const fields = new FormData(event.currentTarget);
    const name = fields.get("name")?.trim();
    if (create && !name) return setError("Enter a wallet name.");
    const amount = Number(fields.get("amount"));
    const path = create ? "" : "/" + wallet.id + (close ? "/close" : "/funds");
    const body = create
      ? { name, openingBalance: amount }
      : close
        ? undefined
        : {
            amount,
            transactionDate: fields.get("date"),
            description: fields.get("note").trim(),
          };
    setError("");
    setSaving(true);
    try {
      const response = await fetch("/api/wallets" + path, {
        method: close ? "PATCH" : "POST",
        headers: {
          Authorization: `Bearer ${token}`,
          ...(body && { "Content-Type": "application/json" }),
        },
        body: JSON.stringify(body),
      });
      if (response.status === 401) return setExpired(true);
      const result = await response.json();
      if (!response.ok) {
        setError(
          Object.values(result.fieldErrors || {}).join(" ") ||
            result.message ||
            "Could not save this change.",
        );
        return;
      }
      onSuccess(
        result,
        create ? "Wallet created" : close ? "Wallet closed" : "Funds added",
      );
    } catch {
      setError(
        "Could not confirm the change. Cancel and refresh wallets before retrying.",
      );
    } finally {
      setSaving(false);
    }
  }

  return (
    <dialog
      ref={dialog}
      className="ws-dialog"
      aria-labelledby="ws-title"
      onCancel={(event) => {
        event.preventDefault();
        if (!saving) onCancel();
      }}
    >
      <h2 id="ws-title">{title}</h2>
      {wallet && (
        <p>
          {wallet.name} · {format(wallet.remainingBalance)} remaining
        </p>
      )}
      <form onSubmit={submit}>
        {create && (
          <label>
            Wallet name
            <input
              name="name"
              placeholder="e.g. Ooty Trip"
              maxLength={100}
              required
            />
          </label>
        )}
        {close ? (
          <p>
            Closing keeps your history and stops deposits and expense changes.
            Any remaining money stays recorded here. You cannot reopen this
            wallet.
          </p>
        ) : (
          <label>
            {create ? "Opening balance (₹)" : "Amount (₹)"}
            <input
              name="amount"
              type="number"
              inputMode="decimal"
              placeholder="0.00"
              min={create ? 0 : 0.01}
              max="9999999999.99"
              step="0.01"
              required
            />
          </label>
        )}
        {kind === "funds" && (
          <>
            <label>
              Received on
              <input
                name="date"
                type="date"
                defaultValue={today()}
                max={today()}
                required
              />
            </label>
            <label>
              Note (optional)
              <input
                name="note"
                placeholder="e.g. Friend's contribution"
                maxLength={255}
              />
            </label>
          </>
        )}
        {error && (
          <p className="ws-error" role="alert">
            {error}
          </p>
        )}
        <div className="ws-actions">
          <button type="button" onClick={onCancel} disabled={saving}>
            Cancel
          </button>
          <button
            type="submit"
            className={close ? "ws-danger" : "ws-main"}
            disabled={saving}
          >
            {saving ? "Saving…" : title}
          </button>
        </div>
      </form>
    </dialog>
  );
}

function WalletCard({ wallet, open }) {
  const funded = Number(wallet.openingBalance) + Number(wallet.totalDeposits);
  const balance = Number(wallet.remainingBalance);
  const used =
    funded > 0
      ? Math.min(100, Math.max(0, (wallet.totalExpenses * 100) / funded))
      : 0;
  const active = wallet.status === "ACTIVE";
  const low = active && funded > 0 && used >= 80;
  return (
    <article className="ws-card">
      <div className="ws-line">
        <h3>{wallet.name}</h3>
        <span
          className={
            !active ? "ws-badge closed" : low ? "ws-badge low" : "ws-badge"
          }
        >
          {!active ? "Closed" : low ? "Low balance" : "Active"}
        </span>
      </div>
      <small>Remaining balance</small>
      <strong>{format(balance)}</strong>
      <progress
        className={low ? "low" : ""}
        value={used}
        max="100"
        aria-label="Percentage spent"
      />
      <div className="ws-line">
        <small>{format(wallet.totalExpenses)} spent</small>
        <small>{Math.round(used)}% used</small>
      </div>
      <dl>
        <div>
          <dt>Opening balance</dt>
          <dd>{format(wallet.openingBalance)}</dd>
        </div>
        <div>
          <dt>Added funds</dt>
          <dd>{format(wallet.totalDeposits)}</dd>
        </div>
      </dl>
      {active && (
        <div className="ws-actions">
          <button
            type="button"
            className="ws-main"
            onClick={() => open({ kind: "funds", wallet })}
          >
            + Add funds
          </button>
          <button type="button" onClick={() => open({ kind: "close", wallet })}>
            Close wallet
          </button>
        </div>
      )}
    </article>
  );
}

export default function WalletSection({
  token,
  wallets,
  refreshKey,
  setWalletData,
  setExpired,
}) {
  const [action, setAction] = useState(null);
  const [message, setMessage] = useState("");
  const [failed, setFailed] = useState(false);
  const [retry, setRetry] = useState(0);

  useEffect(() => {
    const controller = new AbortController();
    async function load() {
      try {
        const response = await fetch("/api/wallets", {
          headers: { Authorization: `Bearer ${token}` },
          signal: controller.signal,
        });
        if (controller.signal.aborted) return;
        if (response.status === 401) return setExpired(true);
        if (!response.ok) throw new Error();
        const data = await response.json();
        if (!Array.isArray(data) || controller.signal.aborted) return;
        setWalletData({ key: refreshKey, items: data });
        setFailed(false);
      } catch {
        if (!controller.signal.aborted) setFailed(true);
      }
    }
    load();
    return () => controller.abort();
  }, [token, refreshKey, retry, setWalletData, setExpired]);

  const active = wallets?.filter((item) => item.status === "ACTIVE") || [];
  const closed = wallets?.filter((item) => item.status === "CLOSED") || [];
  const available =
    active.reduce(
      (sum, item) => sum + Math.round(item.remainingBalance * 100),
      0,
    ) / 100;

  function saved(updated, notice) {
    const items = [
      updated,
      ...wallets.filter((item) => item.id !== updated.id),
    ].sort((a, b) => b.id - a.id);
    setWalletData({ key: refreshKey, items });
    setAction(null);
    setMessage(notice + " · " + updated.name);
  }

  return (
    <section className="ws-panel" aria-labelledby="ws-heading">
      <div className="ws-line">
        <div>
          <h2 id="ws-heading">My wallets</h2>
          {wallets && (
            <small>
              {format(available)} available across active wallets · All dates
            </small>
          )}
        </div>
        <div className="ws-actions">
          <button
            type="button"
            onClick={() => {
              setFailed(false);
              setMessage("");
              setWalletData(null);
              setRetry((n) => n + 1);
            }}
          >
            Refresh
          </button>
          <button
            type="button"
            className="ws-main"
            disabled={!wallets}
            onClick={() => setAction({ kind: "create" })}
          >
            + Create wallet
          </button>
        </div>
      </div>
      {failed ? (
        <p role="alert" className="ws-error">
          Wallets unavailable. Try Refresh.
        </p>
      ) : (
        !wallets && <p role="status">Loading wallets…</p>
      )}
      {message && (
        <p role="status" className="ws-notice">
          {message}
        </p>
      )}
      {wallets && !active.length && (
        <p>Create a wallet for your monthly spending or a trip.</p>
      )}
      {!!active.length && (
        <div className="ws-grid">
          {active.map((w) => (
            <WalletCard key={w.id} wallet={w} open={setAction} />
          ))}
        </div>
      )}
      {!!closed.length && (
        <details>
          <summary>Closed wallets ({closed.length})</summary>
          <div className="ws-grid">
            {closed.map((w) => (
              <WalletCard key={w.id} wallet={w} />
            ))}
          </div>
        </details>
      )}
      {action && wallets && (
        <WalletDialog
          action={action}
          token={token}
          onCancel={() => setAction(null)}
          onSuccess={saved}
          setExpired={setExpired}
        />
      )}
    </section>
  );
}
