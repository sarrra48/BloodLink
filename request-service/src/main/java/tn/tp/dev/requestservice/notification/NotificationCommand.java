package tn.tp.dev.requestservice.notification;

import java.time.Instant;
import java.util.Map;

/** The RabbitMQ message of section 13.6: "send this notification to this person". */
public record NotificationCommand(
        String commandId,            // UUID, unique per message
        String template,             // e.g. "notify.donor.urgent" (= routing key)
        Long recipientId,
        String recipientEmail,
        String recipientName,
        Map<String, String> params,  // values that fill the email template (section 13.6)
        Instant createdAt
) {}