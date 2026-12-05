package tn.tp.dev.requestservice.event;

/** Kafka topic names of section 13.5 (written once, used everywhere). */
public final class Topics {
    private Topics() {}

    public static final String BLOOD_REQUESTS = "blood-requests";
    public static final String DONOR_RESPONSES = "donor-responses";
    public static final String DONATIONS = "donations";
}