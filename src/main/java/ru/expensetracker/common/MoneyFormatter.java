package ru.expensetracker.common;

import org.springframework.context.MessageSource;
import org.springframework.context.i18n.LocaleContextHolder;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.context.request.RequestAttributes;
import org.springframework.web.context.request.RequestContextHolder;
import ru.expensetracker.config.AppProperties;
import ru.expensetracker.security.AppUserDetails;
import ru.expensetracker.user.UserRepository;

import java.math.BigDecimal;
import java.text.NumberFormat;
import java.util.Locale;

/**
 * Форматирование сумм с учётом языка: «1 234,50 сом» / «1,234.50 som».
 * В шаблонах: ${@money.format(amount)} — валюта берётся из профиля пользователя (по умолчанию сом).
 */
@Component("money")
public class MoneyFormatter {

    private static final String CACHE_ATTR = MoneyFormatter.class.getName() + ".currency";

    private final MessageSource messages;
    private final UserRepository users;
    private final String defaultCurrency;

    public MoneyFormatter(MessageSource messages, UserRepository users, AppProperties properties) {
        this.messages = messages;
        this.users = users;
        this.defaultCurrency = properties.defaultCurrency() != null ? properties.defaultCurrency() : "KGS";
    }

    public String format(BigDecimal amount) {
        return format(amount, currentCurrency());
    }

    public String format(BigDecimal amount, String currency) {
        return format(amount, currency, LocaleContextHolder.getLocale());
    }

    public String format(BigDecimal amount, String currency, Locale locale) {
        NumberFormat nf = NumberFormat.getNumberInstance(locale);
        nf.setMinimumFractionDigits(2);
        nf.setMaximumFractionDigits(2);
        String value = nf.format(amount == null ? BigDecimal.ZERO : amount);
        String code = currency == null ? defaultCurrency : currency;
        String label = messages.getMessage("currency." + code, null, code, locale);
        return value + " " + label;
    }

    /** Валюта текущего пользователя; кэшируется на время одного HTTP-запроса. */
    private String currentCurrency() {
        RequestAttributes attrs = RequestContextHolder.getRequestAttributes();
        if (attrs != null && attrs.getAttribute(CACHE_ATTR, RequestAttributes.SCOPE_REQUEST) instanceof String cached) {
            return cached;
        }
        String currency = defaultCurrency;
        var auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth != null && auth.getPrincipal() instanceof AppUserDetails details) {
            currency = users.findById(details.getId()).map(u -> u.getCurrency()).orElse(defaultCurrency);
        }
        if (attrs != null) {
            attrs.setAttribute(CACHE_ATTR, currency, RequestAttributes.SCOPE_REQUEST);
        }
        return currency;
    }
}
