package ru.expensetracker.telegram;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ru.expensetracker.user.User;
import ru.expensetracker.user.UserRepository;
import ru.expensetracker.user.UserService;

import java.security.SecureRandom;
import java.time.LocalDateTime;
import java.util.Optional;

/**
 * Привязка Telegram-чата к аккаунту через одноразовый код: в профиле пользователь получает ссылку
 * t.me/бот?start=КОД, бот получает «/start КОД» и связывает чат с аккаунтом.
 */
@Service
public class TelegramLinkService {

    private static final String ALPHABET = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789";
    private static final int CODE_LENGTH = 8;
    private static final int CODE_TTL_MINUTES = 15;

    private final UserRepository users;
    private final UserService userService;
    private final SecureRandom random = new SecureRandom();

    public TelegramLinkService(UserRepository users, UserService userService) {
        this.users = users;
        this.userService = userService;
    }

    @Transactional
    public String createCode(Long userId) {
        User user = userService.get(userId);
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < CODE_LENGTH; i++) {
            sb.append(ALPHABET.charAt(random.nextInt(ALPHABET.length())));
        }
        user.setTelegramLinkCode(sb.toString());
        user.setTelegramLinkExpires(LocalDateTime.now().plusMinutes(CODE_TTL_MINUTES));
        return sb.toString();
    }

    /** Привязать чат по коду. Пустой результат — код неверный или устарел. */
    @Transactional
    public Optional<User> link(String code, long chatId) {
        if (code == null || code.isBlank()) {
            return Optional.empty();
        }
        Optional<User> found = users.findByTelegramLinkCode(code.trim().toUpperCase());
        if (found.isEmpty() || found.get().getTelegramLinkExpires() == null
                || found.get().getTelegramLinkExpires().isBefore(LocalDateTime.now())) {
            return Optional.empty();
        }
        // один чат — один аккаунт
        users.findByTelegramChatId(chatId).ifPresent(other -> other.setTelegramChatId(null));
        users.flush();
        User user = found.get();
        user.setTelegramChatId(chatId);
        user.setTelegramLinkCode(null);
        user.setTelegramLinkExpires(null);
        return Optional.of(user);
    }

    @Transactional
    public void unlink(Long userId) {
        User user = userService.get(userId);
        user.setTelegramChatId(null);
        user.setTelegramLinkCode(null);
    }

    @Transactional(readOnly = true)
    public Optional<User> findByChat(long chatId) {
        return users.findByTelegramChatId(chatId);
    }
}
