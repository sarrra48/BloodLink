package tn.tp.dev.requestservice.messaging;

import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;
import tools.jackson.databind.json.JsonMapper;

import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Like TP5's CustomerController: rabbitTemplate.convertAndSend(exchange, routingKey, message).
 * The message is the NotificationCommand of section 13.6, sent as a JSON string.
 */
@Component
public class NotificationSender {

    @Autowired
    private RabbitTemplate rabbitTemplate;

    @Autowired
    private JsonMapper jsonMapper;

    /** template = routing key, e.g. "notify.donor.urgent". */
    public void send(String template, Long recipientId, String recipientEmail, String recipientName,
                     Map<String, String> params) {
        Map<String, Object> command = new LinkedHashMap<>();
        command.put("commandId", UUID.randomUUID().toString());
        command.put("template", template);
        command.put("recipientId", recipientId);
        command.put("recipientEmail", recipientEmail);
        command.put("recipientName", recipientName);
        command.put("params", params);
        command.put("createdAt", Instant.now());

        rabbitTemplate.convertAndSend(RabbitConfig.EXCHANGE, template, jsonMapper.writeValueAsString(command));
        System.out.println("RabbitMQ -> " + template + " to " + recipientName + " (" + recipientEmail + ")");
    }
}
