package ru.expensetracker.user;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import ru.expensetracker.notification.EmailNotificationChannel;
import ru.expensetracker.security.CurrentUser;
import ru.expensetracker.telegram.TelegramBotInfo;
import ru.expensetracker.telegram.TelegramLinkService;

@Controller
@RequestMapping("/profile")
public class ProfileController {

    private final UserService userService;
    private final CurrentUser currentUser;
    private final TelegramLinkService telegramLinks;
    private final TelegramBotInfo telegramBot;
    private final EmailNotificationChannel email;

    public ProfileController(UserService userService, CurrentUser currentUser, TelegramLinkService telegramLinks,
                             TelegramBotInfo telegramBot, EmailNotificationChannel email) {
        this.userService = userService;
        this.currentUser = currentUser;
        this.telegramLinks = telegramLinks;
        this.telegramBot = telegramBot;
        this.email = email;
    }

    @GetMapping
    public String profile(Model model) {
        User user = userService.get(currentUser.id());
        model.addAttribute("user", user);
        model.addAttribute("currencies", UserService.SUPPORTED_CURRENCIES);
        model.addAttribute("telegramBot", telegramBot);
        model.addAttribute("emailConfigured", email.isConfigured());
        if (user.getTelegramChatId() == null && user.getTelegramLinkCode() != null
                && user.getTelegramLinkExpires() != null && user.getTelegramLinkExpires().isAfter(java.time.LocalDateTime.now())) {
            model.addAttribute("telegramCode", user.getTelegramLinkCode());
            model.addAttribute("telegramLink", telegramBot.linkUrl(user.getTelegramLinkCode()));
        }
        return "profile";
    }

    @PostMapping("/telegram/link")
    public String telegramLink() {
        telegramLinks.createCode(currentUser.id());
        return "redirect:/profile#telegram";
    }

    @PostMapping("/telegram/unlink")
    public String telegramUnlink(RedirectAttributes redirect) {
        telegramLinks.unlink(currentUser.id());
        redirect.addFlashAttribute("success", "telegram.unlinked");
        return "redirect:/profile#telegram";
    }

    @PostMapping("/notifications")
    public String notificationSettings(@RequestParam(defaultValue = "false") boolean notifyTelegram,
                                       @RequestParam(defaultValue = "false") boolean notifyEmail,
                                       @RequestParam(defaultValue = "false") boolean autoConfirmReceipts,
                                       RedirectAttributes redirect) {
        userService.updateSettings(currentUser.id(), notifyTelegram, notifyEmail, autoConfirmReceipts);
        redirect.addFlashAttribute("success", "profile.saved");
        return "redirect:/profile#notifications";
    }

    @PostMapping
    public String update(@RequestParam String displayName, @RequestParam String currency, RedirectAttributes redirect) {
        if (displayName.isBlank()) {
            redirect.addFlashAttribute("error", "validation.required");
        } else {
            userService.updateProfile(currentUser.id(), displayName, currency);
            redirect.addFlashAttribute("success", "profile.saved");
        }
        return "redirect:/profile";
    }

    @PostMapping("/password")
    public String changePassword(@RequestParam String currentPassword, @RequestParam String newPassword,
                                 RedirectAttributes redirect) {
        if (newPassword.length() < 6) {
            redirect.addFlashAttribute("error", "profile.passwordTooShort");
        } else if (userService.changePassword(currentUser.id(), currentPassword, newPassword)) {
            redirect.addFlashAttribute("success", "profile.passwordChanged");
        } else {
            redirect.addFlashAttribute("error", "profile.wrongPassword");
        }
        return "redirect:/profile";
    }
}
