package ru.expensetracker.security;

import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Component;

/**
 * Id текущего пользователя — и для веб-сессии, и для JWT-токена API.
 */
@Component
public class CurrentUser {

    public Long id() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null) {
            throw new IllegalStateException("Пользователь не аутентифицирован");
        }
        Object principal = auth.getPrincipal();
        if (principal instanceof AppUserDetails details) {
            return details.getId();
        }
        if (principal instanceof Jwt jwt) {
            Object uid = jwt.getClaim(JwtService.USER_ID_CLAIM);
            return uid instanceof Number n ? n.longValue() : Long.valueOf(uid.toString());
        }
        throw new IllegalStateException("Неизвестный тип пользователя: " + principal);
    }
}
