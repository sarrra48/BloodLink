package tn.tp.dev.alertservice.stream;

import org.apache.kafka.common.TopicPartition;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.kafka.listener.ConsumerSeekAware;
import org.springframework.stereotype.Component;
import tools.jackson.databind.json.JsonMapper;

import java.util.Map;

/**
 * Like TP8's OrderConsumer: one listener on the 3 topics, JSON strings.
 * ConsumerSeekAware: re-read the topics from the beginning at every start, so the memory is rebuilt.
 */
@Component
public class KafkaAlertListener implements ConsumerSeekAware {

    @Autowired
    private AlertHub hub;

    @Autowired
    private JsonMapper jsonMapper;

    @KafkaListener(topics = {"blood-requests", "donor-responses", "donations"}, groupId = "alert-service")
    @SuppressWarnings("unchecked")
    public void onMessage(String message) {
        try {
            Map<String, Object> event = jsonMapper.readValue(message, Map.class);
            hub.accept(event);
            System.out.println("Kafka <- " + event.get("eventType") + " (need " + AlertHub.requestId(event) + ")");
        } catch (Exception e) {
            System.out.println("Ignored a message that is not a valid event");
        }
    }

    @Override
    public void onPartitionsAssigned(Map<TopicPartition, Long> assignments, ConsumerSeekCallback callback) {
        callback.seekToBeginning(assignments.keySet());
    }
}
