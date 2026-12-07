package tn.tp.dev.requestservice.model;

public enum Urgency {
    CRITICAL, HIGH, NORMAL;

    /** Starting search radius of section 4.3. */
    public int initialRadiusKm() {
        return switch (this) {
            case CRITICAL -> 20;
            case HIGH -> 15;
            case NORMAL -> 10;
        };
    }
}
