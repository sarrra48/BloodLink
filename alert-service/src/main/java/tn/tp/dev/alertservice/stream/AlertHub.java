package tn.tp.dev.alertservice.stream;

import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Sinks;

import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

/**
 * The heart of alert-service (step 13):
 * - the "radio station": a hot stream (Sinks.Many) that every connected browser listens to;
 * - the memory: requestId -> latest info of the need, updated on every event.
 */
@Slf4j
@Component
public class AlertHub {

    /**
     * multicast = many listeners share the same events;
     * directBestEffort = events sent while nobody listens are dropped (the map keeps the state),
     * and the sink does NOT shut down when the last browser disconnects.
     */
    private final Sinks.Many<AlertEvent> sink = Sinks.many().multicast().directBestEffort();

    private final Map<Long, NeedState> needs = new ConcurrentHashMap<>();

    /** Called by the Kafka listener for every event: update the memory, then broadcast. */
    public void accept(AlertEvent e) {
        updateState(e);
        sink.tryEmitNext(e);   // result ignored on purpose: no listener = nothing to do
    }

    /** The live stream of all events (step 14 filters it per user). */
    public Flux<AlertEvent> events() {
        return sink.asFlux();
    }

    public Optional<NeedState> need(Long requestId) {
        return Optional.ofNullable(needs.get(requestId));
    }

    /** Needs still OPEN: the "current state" sent first when someone connects. */
    public List<NeedState> openNeeds() {
        return needs.values().stream().filter(n -> "OPEN".equals(n.getStatus())).toList();
    }

    public Collection<NeedState> allNeeds() {
        return needs.values();
    }

    private void updateState(AlertEvent e) {
        Long id = e.requestId();
        if (id == null) return;
        switch (e.eventType()) {
            case "RequestCreated" -> {
                NeedState n = new NeedState();
                n.setRequestId(id);
                n.setHospitalId(e.getLong("hospitalId"));
                n.setHospitalName(e.getString("hospitalName"));
                n.setBloodType(e.getString("bloodType"));
                n.setUrgency(e.getString("urgency"));
                n.setCity(e.getString("city"));
                n.setUnitsNeeded(((Number) e.payload().get("unitsNeeded")).intValue());
                n.setStatus("OPEN");
                if (e.payload().get("notifiedDonorIds") instanceof List<?> ids) {
                    ids.forEach(x -> n.getNotifiedDonorIds().add(((Number) x).longValue()));
                }
                needs.put(id, n);
            }
            case "RequestEscalated" -> need(id).ifPresent(n -> {
                if (e.payload().get("newlyNotifiedDonorIds") instanceof List<?> ids) {
                    ids.forEach(x -> n.getNotifiedDonorIds().add(((Number) x).longValue()));
                }
            });
            case "RequestProgressUpdated" -> need(id).ifPresent(n -> {
                n.setUnitsPledged(e.getLong("unitsPledged"));
                n.setUnitsConfirmed(e.getLong("unitsConfirmed"));
            });
            case "RequestClosed" -> need(id).ifPresent(n -> {
                n.setStatus(e.getString("finalStatus"));
                n.setUnitsConfirmed(e.getLong("unitsConfirmed"));
            });
            default -> { /* DonorPledged, PledgeCancelled, PledgeNoShow, DonationConfirmed: no state change */ }
        }
    }
}