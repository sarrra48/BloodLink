package tn.tp.dev.requestservice.event;

import org.apache.kafka.clients.admin.NewTopic;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.config.TopicBuilder;

/** Creates the 3 topics of section 13.5 at startup (3 partitions each). Nothing happens if they already exist. */
@Configuration
public class KafkaTopicsConfig {

    @Bean
    public NewTopic bloodRequestsTopic() {
        return TopicBuilder.name(Topics.BLOOD_REQUESTS).partitions(3).replicas(1).build();
    }

    @Bean
    public NewTopic donorResponsesTopic() {
        return TopicBuilder.name(Topics.DONOR_RESPONSES).partitions(3).replicas(1).build();
    }

    @Bean
    public NewTopic donationsTopic() {
        return TopicBuilder.name(Topics.DONATIONS).partitions(3).replicas(1).build();
    }
}