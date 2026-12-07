package tn.tp.dev.donor.controller;

import java.util.List;
import java.util.Set;

import jakarta.validation.Valid;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import tn.tp.dev.donor.dto.DonorProfileRequest;
import tn.tp.dev.donor.dto.EligibilityResponse;
import tn.tp.dev.donor.dto.EligibleDonorResponse;
import tn.tp.dev.donor.entity.BloodType;
import tn.tp.dev.donor.entity.Donation;
import tn.tp.dev.donor.entity.Donor;
import tn.tp.dev.donor.service.DonationHistoryService;
import tn.tp.dev.donor.service.DonorProfileService;
import tn.tp.dev.donor.service.EligibilityService;
import tn.tp.dev.donor.service.EligibleDonorService;

@RestController
@RequestMapping("/api/donors")
@PreAuthorize("hasRole('DONOR')")
public class DonorController {

    private final DonorProfileService donorProfileService;
    private final EligibilityService eligibilityService;
    private final EligibleDonorService eligibleDonorService;
    private final DonationHistoryService donationHistoryService;

    public DonorController(
            DonorProfileService donorProfileService,
            EligibilityService eligibilityService,
            EligibleDonorService eligibleDonorService, DonationHistoryService donationHistoryService) {

        this.donorProfileService = donorProfileService;
        this.eligibilityService = eligibilityService;
        this.eligibleDonorService = eligibleDonorService;
        this.donationHistoryService = donationHistoryService;
    }

    @PostMapping("/me")
    public ResponseEntity<Donor> createProfile(
            @Valid @RequestBody DonorProfileRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(donorProfileService.createProfile(request));
    }

    @GetMapping("/me")
    public Donor getMyProfile() {
        return donorProfileService.getMyProfile();
    }

    @PutMapping("/me")
    public Donor updateProfile(
            @Valid @RequestBody DonorProfileRequest request) {
        return donorProfileService.updateProfile(request);
    }

    @PatchMapping("/me/availability")
    public Donor toggleAvailability() {
        return donorProfileService.toggleAvailability();
    }

    @GetMapping("/me/eligibility")
    public EligibilityResponse getMyEligibility() {
        Donor donor = donorProfileService.getMyProfile();
        return eligibilityService.checkEligibility(donor);
    }

    @GetMapping("/{id}/eligibility")
    @PreAuthorize("isAuthenticated()")
    public EligibilityResponse getDonorEligibility(@PathVariable Long id) {

        return eligibilityService.checkEligibilityById(id);
    }

    @GetMapping("/eligible")
    @PreAuthorize("hasAnyRole('HOSPITAL', 'ADMIN')")
    public List<EligibleDonorResponse> searchEligibleDonors(
            @RequestParam BloodType bloodType,
            @RequestParam double lat,
            @RequestParam double lng,
            @RequestParam int radiusKm,
            @RequestParam(defaultValue = "NORMAL") String urgency,
            @RequestParam(required = false) Set<Long> excludeIds,
            @RequestParam(defaultValue = "50") int limit) {

        if (excludeIds == null) {
            excludeIds = Set.of();
        }

        return eligibleDonorService.searchEligibleDonors(
                bloodType, lat, lng, radiusKm,
                urgency, excludeIds, limit);
    }

    @GetMapping("/me/donations")
    public List<Donation> getMyDonations() {
        return donationHistoryService.getMyDonations();
    }
}