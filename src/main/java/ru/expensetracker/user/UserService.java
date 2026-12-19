package ru.expensetracker.user;

import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ru.expensetracker.common.NotFoundException;

import java.util.List;

@Service
public class UserService {

    public static final List<String> SUPPORTED_CURRENCIES = List.of("KGS", "USD", "EUR", "RUB", "KZT");

    private final UserRepository users;
    private final PasswordEncoder passwordEncoder;

    public UserService(UserRepository users, PasswordEncoder passwordEncoder) {
        this.users = users;
        this.passwordEncoder = passwordEncoder;
    }

    @Transactional
    public User register(String email, String rawPassword, String displayName) {
        String normalized = email.trim().toLowerCase();
        if (users.existsByEmailIgnoreCase(normalized)) {
            throw new EmailAlreadyUsedException(normalized);
        }
        User user = new User();
        user.setEmail(normalized);
        user.setPasswordHash(passwordEncoder.encode(rawPassword));
        user.setDisplayName(displayName.trim());
        user.setCurrency("KGS");
        return users.save(user);
    }

    @Transactional(readOnly = true)
    public User get(Long id) {
        return users.findById(id).orElseThrow(() -> new NotFoundException("Пользователь не найден"));
    }

    @Transactional
    public User updateProfile(Long id, String displayName, String currency) {
        if (!SUPPORTED_CURRENCIES.contains(currency)) {
            throw new IllegalArgumentException("Неподдерживаемая валюта: " + currency);
        }
        User user = get(id);
        user.setDisplayName(displayName.trim());
        user.setCurrency(currency);
        return user;
    }

    @Transactional
    public User updateSettings(Long id, boolean notifyTelegram, boolean notifyEmail, boolean autoConfirmReceipts) {
        User user = get(id);
        user.setNotifyTelegram(notifyTelegram);
        user.setNotifyEmail(notifyEmail);
        user.setAutoConfirmReceipts(autoConfirmReceipts);
        return user;
    }

    @Transactional
    public boolean changePassword(Long id, String currentPassword, String newPassword) {
        User user = get(id);
        if (!passwordEncoder.matches(currentPassword, user.getPasswordHash())) {
            return false;
        }
        user.setPasswordHash(passwordEncoder.encode(newPassword));
        return true;
    }

    public static class EmailAlreadyUsedException extends IllegalArgumentException {
        public EmailAlreadyUsedException(String email) {
            super("Email уже зарегистрирован: " + email);
        }
    }
}
