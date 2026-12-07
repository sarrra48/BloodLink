package tn.tp.dev.notification.config;

import org.springframework.amqp.core.Binding;
import org.springframework.amqp.core.BindingBuilder;
import org.springframework.amqp.core.Queue;
import org.springframework.amqp.core.TopicExchange;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/** Section 13.6: notification-service declares the exchange, the queue and the binding. */
@Configuration
public class RabbitConfig {

    public static final String EXCHANGE = "bloodlink.notifications";
    public static final String QUEUE = "notifications.email";
    public static final String BINDING_KEY = "notify.#";

    @Bean
    public TopicExchange notificationsExchange() {
        return new TopicExchange(EXCHANGE, true, false);
    }

    @Bean
    public Queue emailQueue() {
        return new Queue(QUEUE, true);
    }

    @Bean
    public Binding emailBinding(Queue emailQueue, TopicExchange notificationsExchange) {
        return BindingBuilder.bind(emailQueue).to(notificationsExchange).with(BINDING_KEY);
    }
}
