package tn.tp.dev.notification.model;

import java.util.Map;

/** Message of section 13.6 (read from a plain JSON string, no Java class name travels). */
public record NotificationCommand(
        String commandId,
        String template,
        Long recipientId,
        String recipientEmail,
        String recipientName,
        Map<String, Object> params,
        String createdAt) {
}
