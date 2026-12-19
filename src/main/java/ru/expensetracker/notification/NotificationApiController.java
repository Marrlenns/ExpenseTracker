package ru.expensetracker.notification;

import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.context.i18n.LocaleContextHolder;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import ru.expensetracker.security.CurrentUser;

import java.time.LocalDateTime;

@RestController
@RequestMapping("/api/v1/notifications")
@Tag(name = "Уведомления")
public class NotificationApiController {

    private final NotificationService notifications;
    private final CurrentUser currentUser;

    public NotificationApiController(NotificationService notifications, CurrentUser currentUser) {
        this.notifications = notifications;
        this.currentUser = currentUser;
    }

    public record NotificationDto(Long id, NotificationType type, String text, String link, boolean read,
                                  LocalDateTime createdAt) {
    }

    @GetMapping
    public Page<NotificationDto> list(@RequestParam(defaultValue = "0") int page) {
        return notifications.list(currentUser.id(), PageRequest.of(page, 30)).map(n -> new NotificationDto(n.getId(),
                n.getType(), notifications.render(n, LocaleContextHolder.getLocale()), n.getLink(), n.isRead(), n.getCreatedAt()));
    }

    @GetMapping("/unread-count")
    public long unreadCount() {
        return notifications.unreadCount(currentUser.id());
    }

    @PostMapping("/read")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void markAllRead() {
        notifications.markAllRead(currentUser.id());
    }
}
