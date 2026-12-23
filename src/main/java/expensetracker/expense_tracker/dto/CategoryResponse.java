package expensetracker.expense_tracker.dto;

import expensetracker.expense_tracker.entity.Category;

/**
 * DTO (Data Transfer Object): a simple class that carries category data
 * from the application back to the client. It is not a database entity.
 *
 * It needs no validation, because the application creates this data itself.
 */
public class CategoryResponse {

    // Private fields: other classes use the getters and setters.
    private Long id;
    private String name;

    // No-argument constructor: creates an empty object.
    public CategoryResponse() {
    }

    // Parameterized constructor: creates an object with its values set.
    // "this.id" is the field, and "id" is the constructor parameter.
    public CategoryResponse(Long id, String name) {
        this.id = id;
        this.name = name;
    }

    // Static method: called on the class itself, without creating an object:
    // CategoryResponse response = CategoryResponse.fromEntity(category);
    // It converts a database entity into this DTO.
    public static CategoryResponse fromEntity(Category category) {
        // Reject null early with a clear message,
        // instead of failing later with a NullPointerException.
        if (category == null) {
            throw new IllegalArgumentException("Category must not be null");
        }

        return new CategoryResponse(category.getId(), category.getName());
    }

    // Getters: return the field values.
    // Jackson uses them to build the JSON response.
    public Long getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    // Setters: change the field values.
    public void setId(Long id) {
        this.id = id;
    }

    public void setName(String name) {
        this.name = name;
    }
}