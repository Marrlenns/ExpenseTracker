package ru.expensetracker.categorization;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import ru.expensetracker.category.CategoryLabels;
import ru.expensetracker.security.CurrentUser;

import java.util.List;

@RestController
@RequestMapping("/api/v1/categorization")
@Tag(name = "Автокатегоризация")
public class CategorizationApiController {

    private final CategorizationService categorization;
    private final CategoryRuleService ruleService;
    private final CategoryLabels labels;
    private final CurrentUser currentUser;

    public CategorizationApiController(CategorizationService categorization, CategoryRuleService ruleService,
                                       CategoryLabels labels, CurrentUser currentUser) {
        this.categorization = categorization;
        this.ruleService = ruleService;
        this.labels = labels;
        this.currentUser = currentUser;
    }

    public record SuggestRequest(String merchant, String text) {
    }

    public record SuggestResponse(Long categoryId, String categoryName, double confidence, String method) {
    }

    public record RuleRequest(@NotBlank String pattern, MatchType matchType, @NotNull Long categoryId,
                              int priority, Boolean active) {
    }

    public record RuleDto(Long id, String pattern, MatchType matchType, Long categoryId, String categoryName,
                          int priority, boolean active, boolean system) {
    }

    private RuleDto toDto(CategoryRule r) {
        return new RuleDto(r.getId(), r.getPattern(), r.getMatchType(), r.getCategory().getId(),
                labels.label(r.getCategory()), r.getPriority(), r.isActive(), r.getUserId() == null);
    }

    @Operation(summary = "Предложить категорию для текста (название товара, магазин)")
    @PostMapping("/suggest")
    public SuggestResponse suggest(@RequestBody SuggestRequest request) {
        CategorySuggestion s = categorization.suggest(currentUser.id(), request.merchant(), request.text());
        return new SuggestResponse(s.category().getId(), labels.label(s.category()), s.confidence(), s.method());
    }

    @Operation(summary = "Правила: свои и системные")
    @GetMapping("/rules")
    public List<RuleDto> rules() {
        List<RuleDto> own = ruleService.userRules(currentUser.id()).stream().map(this::toDto).toList();
        List<RuleDto> system = ruleService.systemRules().stream().map(this::toDto).toList();
        return java.util.stream.Stream.concat(own.stream(), system.stream()).toList();
    }

    @PostMapping("/rules")
    @ResponseStatus(HttpStatus.CREATED)
    public RuleDto createRule(@Valid @RequestBody RuleRequest r) {
        return toDto(ruleService.create(currentUser.id(), r.pattern(), r.matchType(), r.categoryId(), r.priority()));
    }

    @PutMapping("/rules/{id}")
    public RuleDto updateRule(@PathVariable Long id, @Valid @RequestBody RuleRequest r) {
        return toDto(ruleService.update(currentUser.id(), id, r.pattern(), r.matchType(), r.categoryId(),
                r.priority(), r.active() == null || r.active()));
    }

    @DeleteMapping("/rules/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteRule(@PathVariable Long id) {
        ruleService.delete(currentUser.id(), id);
    }
}
