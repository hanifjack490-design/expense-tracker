package expensetracker.expense_tracker.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * DTO (Data Transfer Object): a simple class that carries data
 * from the client to the application. It is not a database entity.
 *
 * It has no id field, because the client does not choose the id.
 */
public class CategoryRequest {

    // Validation annotations: rules that Spring checks when the
    // controller parameter is marked with @Valid.

    // @NotBlank rejects null, empty text and text with only spaces.
    // @Size(max = 100) matches the column length in the categories table.
    // message is the error text produced when a rule fails.
    @NotBlank(message = "Category name is required")
    @Size(max = 100, message = "Category name must not exceed 100 characters")
    private String name; // private: other classes use the getter and setter

    // No-argument constructor: creates an empty object, which Jackson
    // can then fill with values from the JSON request.
    public CategoryRequest() {
    }

    // Parameterized constructor: creates an object with the name already set.
    public CategoryRequest(String name) {
        this.name = name;
    }

    // Getter: returns the value of the private field.
    public String getName() {
        return name;
    }

    // Setter: changes the value of the private field.
    // "this.name" is the field, and "name" is the method parameter.
    public void setName(String name) {
        this.name = name;
    }
}