package ru.expensetracker.notification;

import jakarta.persistence.*;

import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.List;

/**
 * Уведомление в приложении. Текст хранится как ключ из messages*.properties + аргументы,
 * поэтому показывается на языке, выбранном пользователем.
 */
@Entity
@Table(name = "notification")
public class Notification {

    static final String ARG_SEPARATOR = "\u001F";

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "user_id", nullable = false)
    private Long userId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private NotificationType type;

    @Column(name = "message_key", nullable = false, length = 100)
    private String messageKey;

    @Column(name = "message_args", length = 1000)
    private String messageArgs;

    /** Ссылка внутри приложения, например /budgets. */
    private String link;

    @Column(name = "is_read", nullable = false)
    private boolean read;

    @Column(name = "created_at", nullable = false)
    private LocalDateTime createdAt = LocalDateTime.now();

    public Object[] args() {
        return messageArgs == null || messageArgs.isEmpty() ? new Object[0] : messageArgs.split(ARG_SEPARATOR, -1);
    }

    public void setArgs(List<String> args) {
        this.messageArgs = String.join(ARG_SEPARATOR, args);
    }

    public Long getId() { return id; }
    public Long getUserId() { return userId; }
    public void setUserId(Long userId) { this.userId = userId; }
    public NotificationType getType() { return type; }
    public void setType(NotificationType type) { this.type = type; }
    public String getMessageKey() { return messageKey; }
    public void setMessageKey(String messageKey) { this.messageKey = messageKey; }
    public String getMessageArgs() { return messageArgs; }
    public String getLink() { return link; }
    public void setLink(String link) { this.link = link; }
    public boolean isRead() { return read; }
    public void setRead(boolean read) { this.read = read; }
    public LocalDateTime getCreatedAt() { return createdAt; }

    @Override
    public String toString() {
        return messageKey + Arrays.toString(args());
    }
}
