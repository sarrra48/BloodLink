package tn.tp.dev.requestservice.client;

/** One donor returned by GET /api/donors/eligible (section 13.4). */
public record EligibleDonor(
        Long donorId,
        String firstName,
        String email,
        String bloodType,
        double distanceKm
) {}