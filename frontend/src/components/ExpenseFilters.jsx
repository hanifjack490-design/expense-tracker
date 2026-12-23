import { useState, useEffect } from "react";
import "../styles/ExpenseFilters.css";

function ExpenseFilters({ onApply, loading }) {
  const [categories, setCategories] = useState([]);
  const [categoryId, setCategoryId] = useState("");
  const [startDate, setStartDate] = useState("");
  const [endDate, setEndDate] = useState("");
  const [error, setError] = useState("");
  const [categoryError, setCategoryError] = useState("");

  // Load categories from Spring Boot.
  useEffect(() => {
    const controller = new AbortController();

    async function loadCategories() {
      try {
        const response = await fetch("/api/categories", {
          signal: controller.signal,
        });

        if (!response.ok) {
          throw new Error("Unable to load categories.");
        }

        const data = await response.json();
        setCategories(data);
      } catch (err) {
        if (err.name !== "AbortError") {
          setCategoryError(err.message);
        }
      }
    }

    loadCategories();

    return () => controller.abort();
  }, []);

  // Validate and apply filters.
  function handleApply(event) {
    event.preventDefault();
    setError("");

    if ((startDate && !endDate) || (!startDate && endDate)) {
      setError("Please select both dates.");
      return;
    }

    if (startDate && endDate && startDate > endDate) {
      setError("Start date cannot be after end date.");
      return;
    }

    onApply({
      categoryId,
      startDate,
      endDate,
    });
  }

  // Clear all filters.
  function handleReset() {
    setCategoryId("");
    setStartDate("");
    setEndDate("");
    setError("");

    onApply({
      categoryId: "",
      startDate: "",
      endDate: "",
    });
  }

  return (
    <section className="filter-card">
      <h2>Filter Expenses</h2>

      <form className="filter-form" onSubmit={handleApply}>
        <div className="filter-group">
          <label htmlFor="filterCategory">Category</label>

          <select
            id="filterCategory"
            value={categoryId}
            onChange={(e) => setCategoryId(e.target.value)}
          >
            <option value="">All Categories</option>

            {categories.map((category) => (
              <option key={category.id} value={category.id}>
                {category.name}
              </option>
            ))}
          </select>
        </div>

        <div className="filter-group">
          <label htmlFor="startDate">Start Date</label>

          <input
            id="startDate"
            type="date"
            value={startDate}
            onChange={(e) => setStartDate(e.target.value)}
          />
        </div>

        <div className="filter-group">
          <label htmlFor="endDate">End Date</label>

          <input
            id="endDate"
            type="date"
            value={endDate}
            onChange={(e) => setEndDate(e.target.value)}
          />
        </div>

        <div className="filter-actions">
          <button type="submit" className="apply-filter-btn" disabled={loading}>
            Apply Filters
          </button>

          <button
            type="button"
            className="reset-filter-btn"
            onClick={handleReset}
            disabled={loading}
          >
            Reset
          </button>
        </div>
      </form>

      {(error || categoryError) && (
        <p className="error-message" role="alert">
          {error || categoryError}
        </p>
      )}
    </section>
  );
}

export default ExpenseFilters;
