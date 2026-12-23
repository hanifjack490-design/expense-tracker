package expensetracker.expense_tracker.repository;

import expensetracker.expense_tracker.entity.Category;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

/**
 * CategoryRepository: the data access layer for the Category entity.
 *
 * You do NOT write the implementation for this interface. Spring Data JPA creates it
 * automatically at startup, using the method names below to build the SQL queries.
 */
@Repository   // Marks this interface as a repository bean so Spring can find and manage it
public interface CategoryRepository extends JpaRepository<Category, Long> {
    // JpaRepository<Category, Long> means:
    //  - Category is the entity this repository works with (the "categories" table).
    //  - Long is the type of the primary key (the "id" field).
    //
    // By extending JpaRepository, you automatically get methods such as:
    //  save(category), findById(id), findAll(), deleteById(id), count() and more.

    /**
     * Finds a category by its name.
     *
     * Spring Data reads the method name "findByName" and generates this query:
     *   SELECT * FROM categories WHERE name = ?
     *
     * It returns Optional<Category> because no category may match the given name.
     * Optional lets you handle the "not found" case safely, without a NullPointerException.
     *
     * Example usage later in a service:
     *   Optional<Category> food = categoryRepository.findByName("Food");
     */
    Optional<Category> findByName(String name);

    /**
     * Checks whether a category with the given name already exists.
     *
     * Spring Data reads the method name "existsByName" and generates a query similar to:
     *   SELECT COUNT(*) > 0 FROM categories WHERE name = ?
     *
     * It returns true or false. This is useful before creating a new category,
     * so you can avoid duplicate names. The database also enforces this with the UNIQUE constraint.
     *
     * Example usage later in a service:
     *   if (categoryRepository.existsByName("Food")) { ... }
     */
    boolean existsByName(String name);
}
