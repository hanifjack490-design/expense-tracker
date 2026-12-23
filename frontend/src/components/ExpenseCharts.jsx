import { useEffect, useState } from "react";
import {
  ResponsiveContainer,
  PieChart,
  Pie,
  BarChart,
  Bar,
  CartesianGrid,
  XAxis,
  YAxis,
  Tooltip,
} from "recharts";
import "../styles/ExpenseCharts.css";

const palette = [
  "#34d399",
  "#60a5fa",
  "#fbbf24",
  "#c4b5fd",
  "#fb7185",
  "#22d3ee",
];
const money = new Intl.NumberFormat("en-IN", {
  style: "currency",
  currency: "INR",
});
const compact = new Intl.NumberFormat("en-IN", { notation: "compact" });
const monthLabel = new Intl.DateTimeFormat("en-IN", {
  month: "short",
  year: "numeric",
  timeZone: "UTC",
});

// Group by calendar month including year. Add amounts in integer paise.
function buildSeries(rows) {
  const categories = new Map();
  const months = new Map();
  let total = 0;
  for (const row of rows) {
    const amount = Math.round(Number(row.amount) * 100);
    const category = row.categoryName || "Other";
    const month = row.expenseDate.slice(0, 7);
    categories.set(category, (categories.get(category) || 0) + amount);
    months.set(month, (months.get(month) || 0) + amount);
    total += amount;
  }
  return {
    total: total / 100,
    categories: [...categories]
      .sort((a, b) => b[1] - a[1])
      .map(([name, paise], i) => ({
        name,
        value: paise / 100,
        fill: palette[i] || `hsl(${(i * 137.5) % 360}, 75%, 65%)`,
      })),
    months: [...months]
      .sort(([a], [b]) => a.localeCompare(b))
      .map(([month, paise]) => ({
        name: monthLabel.format(new Date(month + "-01T00:00:00Z")),
        value: paise / 100,
      })),
  };
}

function AmountTip({ active, payload }) {
  const item = payload?.[0]?.payload;
  if (!active || !item) return null;
  return (
    <div className="et-tip">
      {item.name} · {money.format(item.value)}
    </div>
  );
}

function Charts({ rows, filtered }) {
  const { categories, months, total } = buildSeries(rows);
  if (!total) return <p className="et-note">No expenses to chart.</p>;
  const scope = filtered ? "Matching expenses" : "All expenses";
  return (
    <section className="et-charts" aria-label="Spending charts">
      <article>
        <h2>Spending by category</h2>
        <p>
          {scope} · {money.format(total)}
        </p>
        <div className="et-donut">
          <ResponsiveContainer width="100%" height={220}>
            <PieChart>
              <Pie
                data={categories}
                dataKey="value"
                nameKey="name"
                innerRadius={69}
                outerRadius={99}
                stroke="#112238"
                strokeWidth={3}
                isAnimationActive={false}
              />
              <Tooltip content={<AmountTip />} />
            </PieChart>
          </ResponsiveContainer>
          <div aria-hidden="true">
            <strong>{categories.length}</strong>
            {categories.length === 1 ? "Category" : "Categories"}
          </div>
        </div>
        <ul>
          {categories.map((item) => (
            <li key={item.name}>
              <i style={{ background: item.fill }} />
              <span>{item.name}</span>
              <small>{((100 * item.value) / total).toFixed(1)}%</small>
              <b>{money.format(item.value)}</b>
            </li>
          ))}
        </ul>
      </article>
      <article>
        <h2>Monthly spending</h2>
        <p>{scope} · Months with spending</p>
        <div className="et-scroll">
          <div style={{ minWidth: months.length * 88 + 66 }}>
            <ResponsiveContainer width="100%" height={270}>
              <BarChart
                data={months}
                margin={{ top: 14, right: 8, bottom: 8, left: 0 }}
              >
                <CartesianGrid
                  vertical={false}
                  stroke="#30465d"
                  strokeDasharray="4 5"
                />
                <XAxis
                  dataKey="name"
                  stroke="#b5c6da"
                  fontSize={12}
                  tickLine={false}
                  tickMargin={10}
                  interval={0}
                />
                <YAxis
                  stroke="#b5c6da"
                  fontSize={12}
                  axisLine={false}
                  tickLine={false}
                  tickFormatter={(v) => "₹" + compact.format(v)}
                />
                <Tooltip
                  content={<AmountTip />}
                  cursor={{ fill: "#ffffff08" }}
                />
                <Bar
                  dataKey="value"
                  fill="#34d399"
                  radius={[7, 7, 0, 0]}
                  maxBarSize={58}
                  isAnimationActive={false}
                />
              </BarChart>
            </ResponsiveContainer>
          </div>
        </div>
        <details>
          <summary>View monthly totals</summary>
          <ul>
            {months.map((month) => (
              <li key={month.name}>
                <span>{month.name}</span>
                <b>{money.format(month.value)}</b>
              </li>
            ))}
          </ul>
        </details>
      </article>
    </section>
  );
}

// The unfiltered table holds only one page. Fetch all rows once per refresh.
function AllExpenses({ token, setExpired }) {
  const [rows, setRows] = useState(null);
  const [failed, setFailed] = useState(false);
  const [retry, setRetry] = useState(0);
  useEffect(() => {
    const controller = new AbortController();
    async function load() {
      try {
        const response = await fetch("/api/expenses", {
          headers: { Authorization: `Bearer ${token}` },
          signal: controller.signal,
        });
        if (controller.signal.aborted) return;
        if (response.status === 401) {
          setExpired(true);
          return;
        }
        if (!response.ok) throw new Error();
        const data = await response.json();
        if (!Array.isArray(data)) throw new Error();
        if (!controller.signal.aborted) setRows(data);
      } catch {
        if (!controller.signal.aborted) setFailed(true);
      }
    }
    load();
    return () => controller.abort();
  }, [token, setExpired, retry]);

  if (failed)
    return (
      <p role="alert" className="et-note">
        Unable to load charts.{" "}
        <button
          type="button"
          onClick={() => {
            setFailed(false);
            setRetry((n) => n + 1);
          }}
        >
          Retry
        </button>
      </p>
    );
  return rows ? (
    <Charts rows={rows} filtered={false} />
  ) : (
    <p className="et-note" role="status">
      Loading charts…
    </p>
  );
}

export default function ExpenseCharts({
  token,
  filteredRows,
  loading,
  setExpired,
}) {
  // Filtered rows already contain all matches, even across multiple pages.
  if (filteredRows !== null) {
    return loading ? null : <Charts rows={filteredRows} filtered />;
  }
  return <AllExpenses token={token} setExpired={setExpired} />;
}
