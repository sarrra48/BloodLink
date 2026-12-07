package tn.tp.dev.requestservice.messaging;

import org.springframework.amqp.core.TopicExchange;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/** Like TP5's RabbitConfig. Only the exchange: the queue belongs to B's notification-service. */
@Configuration
public class RabbitConfig {

    public static final String EXCHANGE = "bloodlink.notifications";

    @Bean
    public TopicExchange exchange() {
        return new TopicExchange(EXCHANGE);
    }
}
