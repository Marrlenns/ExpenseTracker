package ru.expensetracker.config;

import jakarta.servlet.http.HttpServletRequest;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ModelAttribute;
import ru.expensetracker.notification.NotificationService;
import ru.expensetracker.security.AppUserDetails;

/**
 * Общие данные для всех страниц: имя пользователя и текущий путь (для подсветки меню).
 */
@ControllerAdvice(annotations = Controller.class)
public class GlobalModelAdvice {

    private final NotificationService notifications;

    public GlobalModelAdvice(NotificationService notifications) {
        this.notifications = notifications;
    }

    /** Число непрочитанных уведомлений для колокольчика в шапке. */
    @ModelAttribute("unreadNotifications")
    public long unreadNotifications() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth != null && auth.getPrincipal() instanceof AppUserDetails details) {
            return notifications.unreadCount(details.getId());
        }
        return 0;
    }

    @ModelAttribute("currentUserName")
    public String currentUserName() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth != null && auth.getPrincipal() instanceof AppUserDetails details) {
            return details.getDisplayName();
        }
        return null;
    }

    @ModelAttribute("currentPath")
    public String currentPath(HttpServletRequest request) {
        return request.getRequestURI();
    }
}
