package expensetracker.expense_tracker.controller;

import expensetracker.expense_tracker.dto.CategoryResponse;
import expensetracker.expense_tracker.entity.Category;
import expensetracker.expense_tracker.service.CategoryService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.NoSuchElementException;

/**
 * A controller receives HTTP requests and sends back HTTP responses.
 * Business logic stays in the service layer.
 */
// @RestController marks this class as a web controller. Return values are
// written directly to the response body, usually as JSON.
@RestController
// @RequestMapping sets the base URL for every method in this class.
@RequestMapping("/api/categories")
public class CategoryController {

    // final: the service is set once and cannot be replaced.
    private final CategoryService categoryService;

    // Constructor injection: Spring passes in the CategoryService when it
    // creates this controller. With only one constructor,
    // the @Autowired annotation is not needed.
    public CategoryController(CategoryService categoryService) {
        this.categoryService = categoryService;
    }

    // @GetMapping handles HTTP GET requests to /api/categories.
    @GetMapping
    public ResponseEntity<List<CategoryResponse>> getAllCategories() {
        // Convert each entity into a DTO, so entities are never exposed.
        // If there are no categories, the result is an empty list: []
        List<CategoryResponse> responses = categoryService.getAllCategories()
                .stream()
                .map(CategoryResponse::fromEntity)
                .toList();

        // ResponseEntity.ok() sends the list with HTTP status 200 (OK).
        return ResponseEntity.ok(responses);
    }

    // Handles GET requests such as /api/categories/5.
    // {id} is a placeholder, and @PathVariable copies its value into "id".
    @GetMapping("/{id}")
    public ResponseEntity<CategoryResponse> getCategoryById(
            @PathVariable("id") Long id) {

        // IDs start from 1, so zero and negative numbers are invalid.
        // badRequest() sends HTTP status 400.
        if (id <= 0) {
            return ResponseEntity.badRequest().build();
        }

        try {
            Category category = categoryService.getCategoryById(id);

            // Send the DTO with HTTP status 200 (OK).
            return ResponseEntity.ok(CategoryResponse.fromEntity(category));
        } catch (NoSuchElementException ex) {
            // The service found no category with this ID.
            // notFound() sends HTTP status 404.
            return ResponseEntity.notFound().build();
        }
    }
}