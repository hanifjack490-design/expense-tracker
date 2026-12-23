package expensetracker.expense_tracker.exception;

/**
 * Thrown when a request is valid but clashes with existing data.
 * Examples: registering an email that already exists, or creating
 * a category whose name is already taken.
 *
 * Inheritance: "extends RuntimeException" means this class inherits
 * everything from RuntimeException. It is a new, more specific kind of
 * exception, and it can be thrown and caught like any other exception.
 *
 * RuntimeException is an "unchecked" exception, so methods that throw it
 * do not need a "throws" clause.
 *
 * The message should be safe to show to the client, because the
 * exception handler can use it in the response. Never put passwords,
 * SQL or other sensitive details in it.
 */
public class BusinessConflictException extends RuntimeException {

    // Exceptions can be serialized (converted to bytes). This number is a
    // version id for that process. Change it only if the class changes in
    // a way that breaks compatibility with older serialized data.
    private static final long serialVersionUID = 1L;

    /**
     * Creates the exception with a message describing the conflict.
     *
     * A constructor is special code that runs when an object is created
     * with "new". It has the same name as the class and no return type.
     *
     * The super keyword refers to the parent class (RuntimeException).
     * super(message) calls the parent's constructor, which stores the
     * message so that getMessage() can return it later.
     */
    public BusinessConflictException(String message) {
        super(message);
    }

    /**
     * Creates the exception with a message and the original cause.
     * The cause is the earlier exception that led to this one. Keeping it
     * helps developers find the root problem.
     *
     * super(message, cause) calls the parent's matching constructor.
     */
    public BusinessConflictException(String message, Throwable cause) {
        super(message, cause);
    }
}