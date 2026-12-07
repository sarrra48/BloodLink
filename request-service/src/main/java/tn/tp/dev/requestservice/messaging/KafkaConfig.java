package tn.tp.dev.requestservice.messaging;

import org.apache.kafka.clients.admin.NewTopic;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.config.TopicBuilder;

/** The 3 Kafka topics of section 13.5, created at startup with 3 partitions. */
@Configuration
public class KafkaConfig {

    public static final String BLOOD_REQUESTS = "blood-requests";
    public static final String DONOR_RESPONSES = "donor-responses";
    public static final String DONATIONS = "donations";

    @Bean
    public NewTopic bloodRequestsTopic() {
        return TopicBuilder.name(BLOOD_REQUESTS).partitions(3).replicas(1).build();
    }

    @Bean
    public NewTopic donorResponsesTopic() {
        return TopicBuilder.name(DONOR_RESPONSES).partitions(3).replicas(1).build();
    }

    @Bean
    public NewTopic donationsTopic() {
        return TopicBuilder.name(DONATIONS).partitions(3).replicas(1).build();
    }
}
