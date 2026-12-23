import { useState, useEffect, useRef } from "react";
import "../styles/DeleteConfirm.css";

function DeleteConfirm({ expense, token, onClose, onDeleted, onExpired }) {
  const [deleting, setDeleting] = useState(false);
  const [error, setError] = useState("");

  const dialogRef = useRef(null);

  // Open confirmation popup.
  useEffect(() => {
    const dialog = dialogRef.current;

    dialog.showModal();

    return () => dialog.close();
  }, []);

  // Delete expense through Spring Boot API.
  async function handleDelete() {
    if (deleting) return;

    setDeleting(true);
    setError("");

    try {
      const response = await fetch(`/api/expenses/${expense.id}`, {
        method: "DELETE",
        headers: {
          Authorization: `Bearer ${token}`,
        },
      });

      // Handle expired JWT.
      if (response.status === 401) {
        onExpired();
        return;
      }

      if (!response.ok) {
        throw new Error("Unable to delete expense.");
      }

      onDeleted();
    } catch (err) {
      setError(err.message);
    } finally {
      setDeleting(false);
    }
  }

  return (
    <dialog
      ref={dialogRef}
      className="delete-dialog"
      aria-labelledby="delete-title"
      onCancel={(event) => {
        event.preventDefault();
        if (!deleting) onClose();
      }}
    >
      <div className="delete-icon">!</div>

      <h2 id="delete-title">Delete Expense?</h2>

      <p className="delete-message">
        Are you sure you want to delete this expense?
      </p>

      <div className="delete-details">
        <p>{expense.description || "Expense"}</p>

        <strong>
          {new Intl.NumberFormat("en-IN", {
            style: "currency",
            currency: "INR",
          }).format(expense.amount)}
        </strong>
      </div>

      <p className="delete-warning">This action cannot be undone.</p>

      {error && (
        <p className="error-message" role="alert">
          {error}
        </p>
      )}

      <div className="delete-actions">
        <button
          className="delete-cancel"
          onClick={onClose}
          disabled={deleting}
          autoFocus
        >
          Cancel
        </button>

        <button
          className="delete-confirm"
          onClick={handleDelete}
          disabled={deleting}
        >
          {deleting ? "Deleting..." : "Delete"}
        </button>
      </div>
    </dialog>
  );
}

export default DeleteConfirm;
