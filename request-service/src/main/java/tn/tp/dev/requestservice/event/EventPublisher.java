package tn.tp.dev.requestservice.event;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;
import tools.jackson.databind.json.JsonMapper;

import java.time.Instant;
import java.util.UUID;

/**
 * Sends events to Kafka, like TP8's OrderProducer:
 * KafkaTemplate with String key/value + the JSON mapper to turn the event into a JSON string.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class EventPublisher {

    private final KafkaTemplate<String, String> kafkaTemplate;
    private final JsonMapper jsonMapper;

    /**
     * @param topic     one of Topics.*
     * @param key       requestId (or donorId for "donations"): same key = same partition = kept in order
     * @param eventType e.g. "RequestCreated"
     * @param payload   the event fields (a record)
     */
    public void publish(String topic, Object key, String eventType, Object payload) {
        EventEnvelope envelope = new EventEnvelope(
                UUID.randomUUID().toString(), eventType, Instant.now(), 1, payload);
        String json = jsonMapper.writeValueAsString(envelope);
        kafkaTemplate.send(topic, String.valueOf(key), json);
        log.info("Kafka -> {} [key {}] {}", topic, key, eventType);
    }
}