package ru.expensetracker.expense;

import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ru.expensetracker.categorization.CategorizationService;
import ru.expensetracker.categorization.CategorySuggestion;
import ru.expensetracker.category.CategoryService;
import ru.expensetracker.common.NotFoundException;
import ru.expensetracker.user.UserService;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;

@Service
public class ExpenseService {

    private final ExpenseRepository expenses;
    private final CategoryService categoryService;
    private final CategorizationService categorization;
    private final UserService userService;
    private final ApplicationEventPublisher events;

    public ExpenseService(ExpenseRepository expenses, CategoryService categoryService,
                          CategorizationService categorization, UserService userService,
                          ApplicationEventPublisher events) {
        this.expenses = expenses;
        this.categoryService = categoryService;
        this.categorization = categorization;
        this.userService = userService;
        this.events = events;
    }

    @Transactional(readOnly = true)
    public Page<Expense> list(Long userId, ExpenseFilter filter, Pageable pageable) {
        return expenses.findAll(filter.toSpecification(userId), pageable);
    }

    @Transactional(readOnly = true)
    public Expense get(Long userId, Long id) {
        return expenses.findByIdAndUserId(id, userId).orElseThrow(() -> new NotFoundException("Расход не найден"));
    }

    @Transactional
    public Expense create(Long userId, ExpenseForm form) {
        return create(userId, form, ExpenseSource.MANUAL);
    }

    @Transactional
    public Expense create(Long userId, ExpenseForm form, ExpenseSource source) {
        Expense e = new Expense();
        e.setUserId(userId);
        e.setCurrency(userService.get(userId).getCurrency());
        e.setSource(source);
        apply(userId, e, form);
        return saved(e);
    }

    /** Расход, созданный по регулярному платежу. */
    @Transactional
    public Expense createRecurring(Long userId, Long categoryId, BigDecimal amount, LocalDate date,
                                   String merchant, String description) {
        Expense e = new Expense();
        e.setUserId(userId);
        e.setCurrency(userService.get(userId).getCurrency());
        e.setSource(ExpenseSource.RECURRING);
        e.setAmount(amount.setScale(2, RoundingMode.HALF_UP));
        e.setExpenseDate(date);
        e.setCategory(categoryService.getAvailable(userId, categoryId));
        e.setMerchant(merchant);
        e.setDescription(description);
        return saved(e);
    }

    private Expense saved(Expense e) {
        Expense saved = expenses.save(e);
        categorization.invalidate(e.getUserId());
        events.publishEvent(new ExpenseChangedEvent(e.getUserId(), e.getExpenseDate()));
        return saved;
    }

    /** Создание расхода из подтверждённого чека. */
    @Transactional
    public Expense createFromReceipt(Long userId, Long receiptId, BigDecimal amount, LocalDate date,
                                     Long categoryId, String merchant, String description) {
        Expense e = new Expense();
        e.setUserId(userId);
        e.setCurrency(userService.get(userId).getCurrency());
        e.setSource(ExpenseSource.RECEIPT);
        e.setReceiptId(receiptId);
        e.setAmount(amount.setScale(2, RoundingMode.HALF_UP));
        e.setExpenseDate(date != null ? date : LocalDate.now());
        e.setCategory(categoryService.getAvailable(userId, categoryId));
        e.setMerchant(merchant);
        e.setDescription(description);
        return saved(e);
    }

    @Transactional
    public Expense update(Long userId, Long id, ExpenseForm form) {
        Expense e = get(userId, id);
        LocalDate oldDate = e.getExpenseDate();
        apply(userId, e, form);
        categorization.invalidate(userId);
        events.publishEvent(new ExpenseChangedEvent(userId, oldDate));
        if (!oldDate.equals(e.getExpenseDate())) {
            events.publishEvent(new ExpenseChangedEvent(userId, e.getExpenseDate()));
        }
        return e;
    }

    @Transactional
    public void delete(Long userId, Long id) {
        Expense e = get(userId, id);
        expenses.delete(e);
        categorization.invalidate(userId);
        events.publishEvent(new ExpenseChangedEvent(userId, e.getExpenseDate()));
    }

    private void apply(Long userId, Expense e, ExpenseForm form) {
        e.setAmount(form.getAmount().setScale(2, RoundingMode.HALF_UP));
        e.setExpenseDate(form.getExpenseDate());
        e.setMerchant(blankToNull(form.getMerchant()));
        e.setDescription(blankToNull(form.getDescription()));
        if (form.getCategoryId() != null) {
            e.setCategory(categoryService.getAvailable(userId, form.getCategoryId()));
            e.setCategoryConfidence(null);
        } else {
            CategorySuggestion s = categorization.suggest(userId, form.getMerchant(), form.getDescription());
            e.setCategory(s.category());
            e.setCategoryConfidence(s.confidence());
        }
    }

    private static String blankToNull(String s) {
        return s == null || s.isBlank() ? null : s.trim();
    }
}
