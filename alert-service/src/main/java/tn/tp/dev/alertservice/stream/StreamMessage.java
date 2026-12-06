package tn.tp.dev.alertservice.stream;

import com.fasterxml.jackson.annotation.JsonInclude;

/**
 * The data of one SSE event (step 14):
 * which Kafka event caused it, the need as it is now, and the donor's first name for pledge events.
 */
@JsonInclude(JsonInclude.Include.NON_NULL)
public record StreamMessage(
        String eventType,        // RequestCreated, DonorPledged, RequestClosed... or "CurrentState" on connect
        NeedView need,
        String donorFirstName    // only for pledge events on the hospital stream
) {}