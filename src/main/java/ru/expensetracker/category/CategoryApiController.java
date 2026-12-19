package ru.expensetracker.category;

import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import ru.expensetracker.security.CurrentUser;

import java.util.List;

@RestController
@RequestMapping("/api/v1/categories")
@Tag(name = "Категории")
public class CategoryApiController {

    private final CategoryService categoryService;
    private final CategoryLabels labels;
    private final CurrentUser currentUser;

    public CategoryApiController(CategoryService categoryService, CategoryLabels labels, CurrentUser currentUser) {
        this.categoryService = categoryService;
        this.labels = labels;
        this.currentUser = currentUser;
    }

    public record CategoryDto(Long id, String code, String name, String icon, String color, boolean system) {
    }

    public record CategoryRequest(@NotBlank String name, String icon, String color) {
    }

    private CategoryDto toDto(Category c) {
        return new CategoryDto(c.getId(), c.getCode(), labels.label(c), c.getIcon(), c.getColor(), c.isSystem());
    }

    @GetMapping
    public List<CategoryDto> list() {
        return categoryService.available(currentUser.id()).stream().map(this::toDto).toList();
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public CategoryDto create(@Valid @RequestBody CategoryRequest r) {
        return toDto(categoryService.create(currentUser.id(), r.name(), r.icon(), r.color()));
    }

    @PutMapping("/{id}")
    public CategoryDto update(@PathVariable Long id, @Valid @RequestBody CategoryRequest r) {
        return toDto(categoryService.update(currentUser.id(), id, r.name(), r.icon(), r.color()));
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long id) {
        categoryService.delete(currentUser.id(), id);
    }
}
