package tn.tp.dev.alertservice.stream;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.kafka.common.TopicPartition;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.kafka.listener.ConsumerSeekAware;
import org.springframework.stereotype.Component;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

import java.util.Map;

/**
 * Like TP8's OrderConsumer: one @KafkaListener on the 3 topics, receiving JSON strings (step 13).
 * ConsumerSeekAware: at every start, re-read the topics from the beginning, so the memory
 * (needs map) is rebuilt after a restart. "earliest" alone only works the very first time.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class KafkaAlertListener implements ConsumerSeekAware {

    private final AlertHub hub;
    private final JsonMapper jsonMapper;

    @KafkaListener(topics = {"blood-requests", "donor-responses", "donations"}, groupId = "alert-service")
    public void onMessage(String message) {
        try {
            JsonNode root = jsonMapper.readTree(message);
            @SuppressWarnings("unchecked")
            Map<String, Object> payload = jsonMapper.convertValue(root.get("payload"), Map.class);
            Object requestId = payload.get("requestId");
            AlertEvent event = new AlertEvent(
                    root.get("eventId").asString(),
                    root.get("eventType").asString(),
                    requestId == null ? null : ((Number) requestId).longValue(),
                    payload);
            hub.accept(event);
            log.info("Kafka <- {} (need {})", event.eventType(), event.requestId());
        } catch (Exception e) {
            log.warn("Ignored a message that is not a valid event: {}", e.getMessage());
        }
    }

    @Override
    public void onPartitionsAssigned(Map<TopicPartition, Long> assignments, ConsumerSeekCallback callback) {
        callback.seekToBeginning(assignments.keySet());
    }
}