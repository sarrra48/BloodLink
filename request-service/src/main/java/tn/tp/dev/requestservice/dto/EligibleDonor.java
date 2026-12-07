package tn.tp.dev.requestservice.dto;

/** One donor in donor-service's answer to GET /api/donors/eligible (section 13.4). */
public record EligibleDonor(Long donorId, String firstName, String email, String bloodType, double distanceKm) {}
