package expensetracker.expense_tracker.service;

import expensetracker.expense_tracker.entity.Category;
import expensetracker.expense_tracker.repository.CategoryRepository;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.NoSuchElementException;

/**
 * CategoryService: contains the business logic for categories.
 *
 * The controller (added later) will call these methods. The service checks the rules
 * (valid name, no duplicates, category exists) and then asks the repository to read or save data.
 */
@Service                    // Tells Spring: "create one instance of this class and manage it"
@Transactional              // Every public method runs inside a database transaction by default
public class CategoryService {

    // Maximum length of a category name. Must match VARCHAR(100) in the database.
    private static final int MAX_NAME_LENGTH = 100;

    // The repository is the only class that talks to the database for categories.
    // "final" means it is set once in the constructor and never changes.
    private final CategoryRepository categoryRepository;

    /*
     * DEPENDENCY INJECTION (constructor injection):
     * We do not write "new CategoryRepository()" ourselves. Spring sees this constructor,
     * finds the CategoryRepository bean it already created, and passes it in.
     *
     * Constructor injection is preferred over @Autowired on a field because:
     *  - The field can be "final", so it is guaranteed to be set.
     *  - The class is easy to test: you can pass a fake repository in a unit test.
     *  - If a dependency is missing, the application fails at startup, not later at runtime.
     */
    public CategoryService(CategoryRepository categoryRepository) {
        this.categoryRepository = categoryRepository;
    }

    /**
     * Creates a new category.
     *
     * Business rules:
     *  1. The name must not be null or blank.
     *  2. The name is trimmed, so "  Food  " is saved as "Food".
     *  3. The name must be at most 100 characters.
     *  4. No other category may have the same name.
     */
    public Category createCategory(String name) {
        String cleanName = validateAndTrimName(name);

        // Check for duplicates first to give a clear message.
        // The database UNIQUE constraint is still the final safety net if two requests collide.
        if (categoryRepository.existsByName(cleanName)) {
            throw new IllegalStateException("A category with the name '" + cleanName + "' already exists.");
        }

        // Create a new Category object. We do not set the id; MySQL generates it.
        Category category = new Category();
        category.setName(cleanName);

        // save() performs an INSERT and returns the saved object, which now has its generated id.
        return categoryRepository.save(category);
    }

    /**
     * Returns all categories.
     *
     * readOnly = true tells the database and Hibernate that this method only reads data.
     * Hibernate can skip "dirty checking" (looking for changes to save), which is faster.
     */
    @Transactional(readOnly = true)
    public List<Category> getAllCategories() {
        return categoryRepository.findAll();
    }

    /**
     * Returns one category by its id.
     *
     * If no category has this id, we throw NoSuchElementException.
     * findById returns Optional, so orElseThrow() handles the "not found" case in one line.
     */
    @Transactional(readOnly = true)
    public Category getCategoryById(Long id) {
        if (id == null) {
            throw new IllegalArgumentException("Category id must not be null.");
        }

        return categoryRepository.findById(id)
                .orElseThrow(() -> new NoSuchElementException("Category not found with id: " + id));
    }

    /**
     * Updates the name of an existing category.
     *
     * Business rules:
     *  1. The category must exist.
     *  2. The new name must pass the same validation as creation.
     *  3. The new name may be the same as the category's current name (no change is fine).
     *  4. The new name must not belong to a different category.
     *
     * Why is this method NOT readOnly? Because we change the entity, and the change is saved
     * automatically when the transaction commits (this is called "dirty checking").
     */
    public Category updateCategory(Long id, String name) {
        if (id == null) {
            throw new IllegalArgumentException("Category id must not be null.");
        }

        // Load the existing category. Inside a transaction, this object is "managed" by Hibernate,
        // so any change we make to it is tracked and saved when the transaction commits.
        Category category = categoryRepository.findById(id)
                .orElseThrow(() -> new NoSuchElementException("Category not found with id: " + id));

        String cleanName = validateAndTrimName(name);

        // Look for a category that already has this name.
        // If one exists AND it is a different category, the name is taken.
        // If it is the same category, the user is just keeping the old name, which is allowed.
        categoryRepository.findByName(cleanName).ifPresent(existing -> {
            if (!existing.getId().equals(id)) {
                throw new IllegalStateException("A category with the name '" + cleanName + "' already exists.");
            }
        });

        category.setName(cleanName);

        // Force the UPDATE to run now, so a UNIQUE violation is caught here
        // instead of later, when the transaction commits.
        try {
            categoryRepository.flush();
        } catch (DataIntegrityViolationException ex) {
            throw new IllegalStateException("Could not update category. The name may already be in use.", ex);
        }

        return category;
    }

    /**
     * Deletes a category.
     *
     * Expenses point to categories with a foreign key (expenses.category_id -> categories.id).
     * If any expense uses this category, MySQL refuses the delete. That is intentional:
     * we never delete expenses just because a category is removed.
     *
     * We let the database enforce this rule and translate its error into a clear message.
     */
    public void deleteCategory(Long id) {
        if (id == null) {
            throw new IllegalArgumentException("Category id must not be null.");
        }

        Category category = categoryRepository.findById(id)
                .orElseThrow(() -> new NoSuchElementException("Category not found with id: " + id));

        try {
            categoryRepository.delete(category);
            // flush() sends the DELETE to MySQL immediately, so a foreign key error
            // appears here and we can catch it. Without flush, it would only appear at commit.
            categoryRepository.flush();
        } catch (DataIntegrityViolationException ex) {
            throw new IllegalStateException(
                    "Cannot delete category " + id + " because expenses are using it.", ex);
        }
    }

    /**
     * Shared validation for category names. Used by create and update.
     *
     * Returns the trimmed name so the caller always saves the clean version.
     * This is a private helper, so other classes cannot call it directly.
     */
    private String validateAndTrimName(String name) {
        if (name == null) {
            throw new IllegalArgumentException("Category name must not be null.");
        }

        // trim() removes spaces at the start and end. "   " becomes "", which isBlank() catches.
        String cleanName = name.trim();

        if (cleanName.isBlank()) {
            throw new IllegalArgumentException("Category name must not be blank.");
        }

        if (cleanName.length() > MAX_NAME_LENGTH) {
            throw new IllegalArgumentException(
                    "Category name must be at most " + MAX_NAME_LENGTH + " characters.");
        }

        return cleanName;
    }
}