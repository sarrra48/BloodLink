package tn.tp.dev.alertservice.controller;

import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.http.codec.ServerSentEvent;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Flux;
import tn.tp.dev.alertservice.security.AuthAttributes;
import tn.tp.dev.alertservice.stream.*;

import java.time.Duration;
import java.time.Instant;
import java.util.Set;

/**
 * Step 14: the 3 live streams (Server-Sent Events), like TP7's controllers but endless.
 * Each stream = current state first, then the live events (filtered for this user), plus a heartbeat.
 */
@RestController
@RequestMapping("/api/alerts/stream")
@RequiredArgsConstructor
public class AlertStreamController {

    private static final Set<String> PLEDGE_EVENTS =
            Set.of("DonorPledged", "PledgeCancelled", "PledgeNoShow", "DonationConfirmed");

    private final AlertHub hub;

    /** GET /api/alerts/stream/donor - alerts for the logged-in donor (role checked by JwtWebFilter). */
    @GetMapping(value = "/donor", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public Flux<ServerSentEvent<Object>> donorStream(ServerWebExchange exchange) {
        Long me = AuthAttributes.userId(exchange);

        // 1. current state: the OPEN needs I was alerted about
        Flux<ServerSentEvent<Object>> current = Flux.fromIterable(hub.openNeeds())
                .filter(n -> n.getNotifiedDonorIds().contains(me))
                .map(n -> sse("alert", new StreamMessage("CurrentState", NeedView.of(n), null)));

        // 2. live: new alerts for me, my own pledge events, and the closing of needs I was alerted about
        Flux<ServerSentEvent<Object>> live = hub.events()
                .filter(e -> isForDonor(e, me))
                .map(e -> sse(sseName(e), message(e, false)));

        return withHeartbeat(current.concatWith(live));
    }

    /** GET /api/alerts/stream/hospital/{requestId} - live progress of one need, for its hospital (or an admin). */
    @GetMapping(value = "/hospital/{requestId}", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public ResponseEntity<Flux<ServerSentEvent<Object>>> hospitalStream(@PathVariable Long requestId,
                                                                        ServerWebExchange exchange) {
        NeedState need = hub.need(requestId).orElse(null);
        if (need == null) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND).build();
        }
        boolean admin = "ADMIN".equals(AuthAttributes.role(exchange));
        if (!admin && !need.getHospitalId().equals(AuthAttributes.userId(exchange))) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN).build();   // another hospital's need
        }

        Flux<ServerSentEvent<Object>> current = Flux.just(
                sse("progress", new StreamMessage("CurrentState", NeedView.of(need), null)));
        Flux<ServerSentEvent<Object>> live = hub.events()
                .filter(e -> requestId.equals(e.requestId()))
                .filter(e -> !"RequestCreated".equals(e.eventType()))
                .map(e -> sse(sseName(e), message(e, false)));

        return ResponseEntity.ok(withHeartbeat(current.concatWith(live)));
    }

    /** GET /api/alerts/stream/public - anonymized board of open needs, no token needed. */
    @GetMapping(value = "/public", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public Flux<ServerSentEvent<Object>> publicStream() {
        Flux<ServerSentEvent<Object>> current = Flux.fromIterable(hub.openNeeds())
                .map(n -> sse("alert", new StreamMessage("CurrentState", NeedView.anonymous(n), null)));
        Flux<ServerSentEvent<Object>> live = hub.events()
                .filter(e -> Set.of("RequestCreated", "RequestProgressUpdated", "RequestClosed").contains(e.eventType()))
                .map(e -> sse(sseName(e), message(e, true)));
        return withHeartbeat(current.concatWith(live));
    }

    // ------------------------------------------------------------------ helpers

    /** Is this event interesting for donor "me"? */
    private boolean isForDonor(AlertEvent e, Long me) {
        NeedState n = hub.need(e.requestId()).orElse(null);
        return switch (e.eventType()) {
            case "RequestCreated" -> n != null && n.getNotifiedDonorIds().contains(me);
            case "RequestEscalated" -> e.payload().get("newlyNotifiedDonorIds") instanceof java.util.List<?> ids
                    && ids.stream().anyMatch(x -> ((Number) x).longValue() == me);
            case "RequestClosed" -> n != null && n.getNotifiedDonorIds().contains(me);
            default -> PLEDGE_EVENTS.contains(e.eventType()) && me.equals(e.getLong("donorId"));
        };
    }

    /** SSE event name: alert (new need), progress (pledges, counts), closed. */
    private static String sseName(AlertEvent e) {
        return switch (e.eventType()) {
            case "RequestCreated", "RequestEscalated" -> "alert";
            case "RequestClosed" -> "closed";
            default -> "progress";
        };
    }

    /** Builds the data of an SSE event from a Kafka event + the need as it is now in memory. */
    private StreamMessage message(AlertEvent e, boolean anonymous) {
        NeedState n = hub.need(e.requestId()).orElse(null);
        NeedView view = n == null ? null : (anonymous ? NeedView.anonymous(n) : NeedView.of(n));
        String donor = anonymous ? null : e.getString("donorFirstName");
        return new StreamMessage(e.eventType(), view, donor);
    }

    private static ServerSentEvent<Object> sse(String name, Object data) {
        return ServerSentEvent.builder(data).event(name).id(Instant.now().toString()).build();
    }

    /** Adds a comment line every 15 s so proxies and browsers keep the connection open. */
    private static Flux<ServerSentEvent<Object>> withHeartbeat(Flux<ServerSentEvent<Object>> stream) {
        Flux<ServerSentEvent<Object>> heartbeat = Flux.interval(Duration.ofSeconds(15))
                .map(i -> ServerSentEvent.builder().comment("keep-alive").build());
        return Flux.merge(stream, heartbeat);
    }
}