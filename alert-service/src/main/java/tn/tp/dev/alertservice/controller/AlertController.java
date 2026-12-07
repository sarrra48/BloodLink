package tn.tp.dev.alertservice.controller;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.http.codec.ServerSentEvent;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Flux;
import tn.tp.dev.alertservice.stream.AlertHub;
import tn.tp.dev.alertservice.stream.NeedState;

import java.time.Duration;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * The 3 live streams (Server-Sent Events). Like TP7's controllers returning Flux, but endless.
 * Each stream = current state first, then the live events, + a heartbeat every 15 s.
 */
@RestController
@RequestMapping("/api/alerts/stream")
public class AlertController {

    @Autowired
    private AlertHub hub;

    /** The logged-in donor's alerts. */
    @GetMapping(value = "/donor", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public Flux<ServerSentEvent<Object>> donorStream(ServerWebExchange exchange) {
        Long me = exchange.getAttribute("userId");

        Flux<ServerSentEvent<Object>> current = Flux.fromIterable(hub.openNeeds())
                .filter(n -> n.getNotifiedDonorIds().contains(me))
                .map(n -> sse("alert", message("CurrentState", n, false, null)));

        Flux<ServerSentEvent<Object>> live = hub.events()
                .filter(e -> isForDonor(e, me))
                .map(e -> sse(sseName(e), toMessage(e, false)));

        return withHeartbeat(current.concatWith(live));
    }

    /** Live progress of one need, for the hospital that owns it (or an admin). */
    @GetMapping(value = "/hospital/{requestId}", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public ResponseEntity<Flux<ServerSentEvent<Object>>> hospitalStream(@PathVariable Long requestId,
                                                                       ServerWebExchange exchange) {
        NeedState need = hub.need(requestId);
        if (need == null) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND).build();
        }
        boolean admin = "ADMIN".equals(exchange.getAttribute("role"));
        if (!admin && !need.getHospitalId().equals(exchange.getAttribute("userId"))) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN).build();
        }

        Flux<ServerSentEvent<Object>> current = Flux.just(sse("progress", message("CurrentState", need, false, null)));
        Flux<ServerSentEvent<Object>> live = hub.events()
                .filter(e -> requestId.equals(AlertHub.requestId(e)) && !"RequestCreated".equals(AlertHub.type(e)))
                .map(e -> sse(sseName(e), toMessage(e, false)));

        return ResponseEntity.ok(withHeartbeat(current.concatWith(live)));
    }

    /** Anonymized board of open needs (no token needed, no hospital name). */
    @GetMapping(value = "/public", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public Flux<ServerSentEvent<Object>> publicStream() {
        Flux<ServerSentEvent<Object>> current = Flux.fromIterable(hub.openNeeds())
                .map(n -> sse("alert", message("CurrentState", n, true, null)));

        List<String> publicEvents = List.of("RequestCreated", "RequestProgressUpdated", "RequestClosed");
        Flux<ServerSentEvent<Object>> live = hub.events()
                .filter(e -> publicEvents.contains(AlertHub.type(e)))
                .map(e -> sse(sseName(e), toMessage(e, true)));

        return withHeartbeat(current.concatWith(live));
    }

    // ------------------------------------------------------------------ helpers

    /** Is this event for donor "me"? Needs he was alerted about, and his own pledges. */
    private boolean isForDonor(Map<String, Object> event, Long me) {
        String type = AlertHub.type(event);
        NeedState need = hub.need(AlertHub.requestId(event));
        if (type.equals("RequestCreated") || type.equals("RequestClosed")) {
            return need != null && need.getNotifiedDonorIds().contains(me);
        }
        return me.equals(AlertHub.number(AlertHub.payload(event), "donorId"));
    }

    /** SSE event name: alert (new need), progress (pledges and counts), closed. */
    private static String sseName(Map<String, Object> event) {
        String type = AlertHub.type(event);
        if (type.equals("RequestCreated")) return "alert";
        if (type.equals("RequestClosed")) return "closed";
        return "progress";
    }

    private Map<String, Object> toMessage(Map<String, Object> event, boolean anonymous) {
        String donorFirstName = anonymous ? null : (String) AlertHub.payload(event).get("donorFirstName");
        return message(AlertHub.type(event), hub.need(AlertHub.requestId(event)), anonymous, donorFirstName);
    }

    /** {"eventType": ..., "need": {...}, "donorFirstName": ...}. No donor ids, no emails. */
    private static Map<String, Object> message(String eventType, NeedState n, boolean anonymous, String donorFirstName) {
        Map<String, Object> need = new LinkedHashMap<>();
        if (n != null) {
            need.put("requestId", n.getRequestId());
            if (!anonymous) need.put("hospitalName", n.getHospitalName());
            need.put("bloodType", n.getBloodType());
            need.put("urgency", n.getUrgency());
            need.put("city", n.getCity());
            need.put("unitsNeeded", n.getUnitsNeeded());
            need.put("unitsPledged", n.getUnitsPledged());
            need.put("unitsConfirmed", n.getUnitsConfirmed());
            need.put("status", n.getStatus());
        }
        Map<String, Object> message = new LinkedHashMap<>();
        message.put("eventType", eventType);
        message.put("need", need);
        if (donorFirstName != null) message.put("donorFirstName", donorFirstName);
        return message;
    }

    private static ServerSentEvent<Object> sse(String name, Object data) {
        return ServerSentEvent.builder(data).event(name).build();
    }

    /** A comment line every 15 s keeps the connection open. */
    private static Flux<ServerSentEvent<Object>> withHeartbeat(Flux<ServerSentEvent<Object>> stream) {
        Flux<ServerSentEvent<Object>> heartbeat = Flux.interval(Duration.ofSeconds(15))
                .map(i -> ServerSentEvent.builder().comment("keep-alive").build());
        return Flux.merge(stream, heartbeat);
    }
}
