package expensetracker.expense_tracker.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/**
 * Category entity: maps to the "categories" table in the "expense_tracker" MySQL database.
 *
 * A category groups expenses, for example "Food", "Travel" or "Bills".
 */
@Entity                        // Tells JPA/Hibernate: "this class is a database table"
@Table(name = "categories")    // The name of the table in MySQL
public class Category {

    // Primary key. IDENTITY means MySQL assigns the id automatically (AUTO_INCREMENT).
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id")
    private Long id;

    // VARCHAR(100) NOT NULL UNIQUE - every category name must be different from the others
    @Column(name = "name", length = 100, nullable = false, unique = true)
    private String name;

    // JPA requires a no-argument constructor so it can create Category objects when reading from the database.
    public Category() {
    }

    // Convenience constructor so we can create a Category in one line.
    // The id is not passed in because the database generates it.
    public Category(String name) {
        this.name = name;
    }

    // ---------- Getters and Setters ----------

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    // Helpful for debugging and logging.
    @Override
    public String toString() {
        return "Category{id=" + id + ", name='" + name + "'}";
    }
}