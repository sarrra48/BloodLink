package tn.tp.dev.donor.service;

import java.util.List;

import org.springframework.stereotype.Service;

import tn.tp.dev.common.security.CurrentUser;
import tn.tp.dev.common.security.CurrentUserService;
import tn.tp.dev.donor.entity.Donation;
import tn.tp.dev.donor.repository.DonationRepository;

@Service
public class DonationHistoryService {

    private final DonationRepository donationRepository;
    private final CurrentUserService currentUserService;

    public DonationHistoryService(
            DonationRepository donationRepository,
            CurrentUserService currentUserService) {
        this.donationRepository = donationRepository;
        this.currentUserService = currentUserService;
    }

    public List<Donation> getMyDonations() {

        CurrentUser currentUser = currentUserService.getCurrentUser();

        return donationRepository
                .findByDonorIdOrderByDonatedAtDesc(currentUser.getUserId());
    }
}