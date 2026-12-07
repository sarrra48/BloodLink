package tn.tp.dev.requestservice.messaging;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;
import tools.jackson.databind.json.JsonMapper;

import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;

/** Like TP8's OrderProducer: sends events to Kafka as JSON strings, in the envelope of section 13.5. */
@Component
public class EventPublisher {

    @Autowired
    private KafkaTemplate<String, String> kafkaTemplate;

    @Autowired
    private JsonMapper jsonMapper;

    public void publish(String topic, Object key, String eventType, Map<String, Object> payload) {
        Map<String, Object> event = new LinkedHashMap<>();
        event.put("eventId", UUID.randomUUID().toString());
        event.put("eventType", eventType);
        event.put("occurredAt", Instant.now());
        event.put("version", 1);
        event.put("payload", payload);

        String json = jsonMapper.writeValueAsString(event);
        kafkaTemplate.send(topic, String.valueOf(key), json);
        System.out.println("Kafka -> " + topic + " [key " + key + "] " + eventType);
    }
}
