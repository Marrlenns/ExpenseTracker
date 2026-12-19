package ru.expensetracker.security;

import org.springframework.security.core.authority.AuthorityUtils;
import org.springframework.security.core.userdetails.User;

/**
 * Пользователь Spring Security с id из базы — чтобы не искать его по email в каждом запросе.
 */
public class AppUserDetails extends User {

    private final Long id;
    private final String displayName;

    public AppUserDetails(ru.expensetracker.user.User user) {
        super(user.getEmail(), user.getPasswordHash(), AuthorityUtils.createAuthorityList("ROLE_USER"));
        this.id = user.getId();
        this.displayName = user.getDisplayName();
    }

    public Long getId() {
        return id;
    }

    public String getDisplayName() {
        return displayName;
    }
}
