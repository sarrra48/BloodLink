package tn.tp.dev.requestservice.notification;

/** Template names = routing keys of section 13.6 (the ones request-service sends). */
public final class Templates {
    private Templates() {}

    public static final String DONOR_URGENT = "notify.donor.urgent";
    public static final String DONOR_THANKS = "notify.donor.thanks";
    public static final String HOSPITAL_PLEDGE = "notify.hospital.pledge";
    public static final String HOSPITAL_CLOSED = "notify.hospital.closed";
}