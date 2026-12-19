package ru.expensetracker.user;

import jakarta.persistence.*;

import java.time.LocalDateTime;

@Entity
@Table(name = "app_user")
public class User {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true)
    private String email;

    @Column(name = "password_hash", nullable = false)
    private String passwordHash;

    @Column(name = "display_name", nullable = false)
    private String displayName;

    /** Основная валюта пользователя, по умолчанию сом (KGS). */
    @Column(nullable = false, length = 3)
    private String currency = "KGS";

    @Column(name = "created_at", nullable = false)
    private LocalDateTime createdAt = LocalDateTime.now();

    /** Чат Telegram, привязанный к аккаунту (null — бот не подключён). */
    @Column(name = "telegram_chat_id")
    private Long telegramChatId;

    /** Одноразовый код для привязки Telegram и срок его действия. */
    @Column(name = "telegram_link_code", length = 20)
    private String telegramLinkCode;

    @Column(name = "telegram_link_expires")
    private LocalDateTime telegramLinkExpires;

    @Column(name = "notify_telegram", nullable = false)
    private boolean notifyTelegram = true;

    @Column(name = "notify_email", nullable = false)
    private boolean notifyEmail = false;

    /** Сразу добавлять распознанные чеки в расходы, без экрана подтверждения. */
    @Column(name = "auto_confirm_receipts", nullable = false)
    private boolean autoConfirmReceipts = true;

    public Long getId() { return id; }
    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }
    public String getPasswordHash() { return passwordHash; }
    public void setPasswordHash(String passwordHash) { this.passwordHash = passwordHash; }
    public String getDisplayName() { return displayName; }
    public void setDisplayName(String displayName) { this.displayName = displayName; }
    public String getCurrency() { return currency; }
    public void setCurrency(String currency) { this.currency = currency; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public Long getTelegramChatId() { return telegramChatId; }
    public void setTelegramChatId(Long telegramChatId) { this.telegramChatId = telegramChatId; }
    public String getTelegramLinkCode() { return telegramLinkCode; }
    public void setTelegramLinkCode(String telegramLinkCode) { this.telegramLinkCode = telegramLinkCode; }
    public LocalDateTime getTelegramLinkExpires() { return telegramLinkExpires; }
    public void setTelegramLinkExpires(LocalDateTime telegramLinkExpires) { this.telegramLinkExpires = telegramLinkExpires; }
    public boolean isNotifyTelegram() { return notifyTelegram; }
    public void setNotifyTelegram(boolean notifyTelegram) { this.notifyTelegram = notifyTelegram; }
    public boolean isNotifyEmail() { return notifyEmail; }
    public boolean isAutoConfirmReceipts() { return autoConfirmReceipts; }
    public void setAutoConfirmReceipts(boolean autoConfirmReceipts) { this.autoConfirmReceipts = autoConfirmReceipts; }
    public void setNotifyEmail(boolean notifyEmail) { this.notifyEmail = notifyEmail; }
}
