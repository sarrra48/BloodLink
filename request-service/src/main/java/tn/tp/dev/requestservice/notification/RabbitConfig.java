package tn.tp.dev.requestservice.notification;

import org.springframework.amqp.core.TopicExchange;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Like TP5's RabbitConfig: declares the topic exchange of section 13.6.
 * Only the exchange: the queue "notifications.email" belongs to B's notification-service.
 */
@Configuration
public class RabbitConfig {

    public static final String EXCHANGE = "bloodlink.notifications";

    @Bean
    public TopicExchange notificationsExchange() {
        return new TopicExchange(EXCHANGE);
    }
}