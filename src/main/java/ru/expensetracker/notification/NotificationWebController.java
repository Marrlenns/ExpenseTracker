package ru.expensetracker.notification;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import ru.expensetracker.security.CurrentUser;

@Controller
@RequestMapping("/notifications")
public class NotificationWebController {

    private final NotificationService notifications;
    private final CurrentUser currentUser;

    public NotificationWebController(NotificationService notifications, CurrentUser currentUser) {
        this.notifications = notifications;
        this.currentUser = currentUser;
    }

    @GetMapping
    public String list(@RequestParam(defaultValue = "0") int page, Model model) {
        Page<Notification> result = notifications.list(currentUser.id(), PageRequest.of(Math.max(page, 0), 30));
        model.addAttribute("page", result);
        return "notifications";
    }

    @PostMapping("/read")
    public String markAllRead() {
        notifications.markAllRead(currentUser.id());
        return "redirect:/notifications";
    }
}
