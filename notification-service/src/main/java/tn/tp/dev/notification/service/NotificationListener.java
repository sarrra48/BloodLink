package tn.tp.dev.notification.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.AmqpRejectAndDontRequeueException;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Component;
import tools.jackson.databind.json.JsonMapper;
import tn.tp.dev.notification.config.RabbitConfig;
import tn.tp.dev.notification.model.Notification;
import tn.tp.dev.notification.model.NotificationCommand;
import tn.tp.dev.notification.model.NotificationStatus;
import tn.tp.dev.notification.repo.NotificationRepository;

import java.time.Instant;

@Component
public class NotificationListener {

    private static final Logger log = LoggerFactory.getLogger(NotificationListener.class);

    private final JsonMapper mapper = JsonMapper.builder().build();
    private final TemplateRenderer renderer;
    private final JavaMailSender mailSender;
    private final NotificationRepository repository;
    private final String from;

    public NotificationListener(TemplateRenderer renderer, JavaMailSender mailSender,
                                NotificationRepository repository,
                                @Value("${bloodlink.mail.from}") String from) {
        this.renderer = renderer;
        this.mailSender = mailSender;
        this.repository = repository;
        this.from = from;
    }

    /** The message is a plain JSON String (content type text/plain), see 13.6. */
    @RabbitListener(queues = RabbitConfig.QUEUE)
    public void onMessage(String body) {
        NotificationCommand cmd;
        TemplateRenderer.Rendered mail;
        try {
            cmd = mapper.readValue(body, NotificationCommand.class);
            mail = renderer.render(cmd);
        } catch (Exception e) {
            log.error("Unreadable notification command, rejected: {}", body, e);
            // never requeue a poisoned message (with the DLQ bonus it ends in the dead-letter queue)
            throw new AmqpRejectAndDontRequeueException("Invalid notification command", e);
        }

        Notification n = new Notification();
        n.setCommandId(cmd.commandId());
        n.setRecipientId(cmd.recipientId());
        n.setRecipientEmail(cmd.recipientEmail());
        n.setTemplate(cmd.template());
        n.setSubject(mail.subject());
        n.setSentAt(Instant.now());

        try {
            SimpleMailMessage msg = new SimpleMailMessage();
            msg.setFrom(from);
            msg.setTo(cmd.recipientEmail());
            msg.setSubject(mail.subject());
            msg.setText(mail.text());
            mailSender.send(msg);
            n.setStatus(NotificationStatus.SENT);
            repository.save(n);
            log.info("Email '{}' sent to {}", mail.subject(), cmd.recipientEmail());
        } catch (Exception e) {
            n.setStatus(NotificationStatus.FAILED);
            n.setError(String.valueOf(e.getMessage()));
            repository.save(n);
            log.error("Email sending failed for command {}", cmd.commandId(), e);
            throw new AmqpRejectAndDontRequeueException("Email sending failed", e);
        }
    }
}
