package tn.tp.dev.requestservice.notification;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.stereotype.Component;
import tools.jackson.databind.json.JsonMapper;

import java.time.Instant;
import java.util.Map;
import java.util.UUID;

/**
 * Sends notification commands to RabbitMQ, like TP5's CustomerController:
 * rabbitTemplate.convertAndSend(exchange, routingKey, message).
 * The message is a JSON String (section 13.6), so no Java class name travels with it.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class NotificationSender {

    private final RabbitTemplate rabbitTemplate;
    private final JsonMapper jsonMapper;

    public void send(String template, Long recipientId, String recipientEmail, String recipientName,
                     Map<String, String> params) {
        NotificationCommand command = new NotificationCommand(
                UUID.randomUUID().toString(), template, recipientId, recipientEmail, recipientName,
                params, Instant.now());
        String json = jsonMapper.writeValueAsString(command);
        // routing key = template name; a String is sent with content type text/plain
        rabbitTemplate.convertAndSend(RabbitConfig.EXCHANGE, template, json);
        log.info("RabbitMQ -> {} to {} ({})", template, recipientName, recipientEmail);
    }
}