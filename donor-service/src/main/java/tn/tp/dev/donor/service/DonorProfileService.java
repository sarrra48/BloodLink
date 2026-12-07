package tn.tp.dev.donor.service;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import tn.tp.dev.common.security.CurrentUser;
import tn.tp.dev.common.security.CurrentUserService;
import tn.tp.dev.donor.dto.DonorProfileRequest;
import tn.tp.dev.donor.entity.Donor;
import tn.tp.dev.donor.repository.DonorRepository;

@Service
public class DonorProfileService {

    private final DonorRepository donorRepository;
    private final CurrentUserService currentUserService;

    public DonorProfileService(
            DonorRepository donorRepository,
            CurrentUserService currentUserService) {
        this.donorRepository = donorRepository;
        this.currentUserService = currentUserService;
    }

    public Donor createProfile(DonorProfileRequest request) {
        CurrentUser user = currentUserService.getCurrentUser();

        if (donorRepository.existsById(user.getUserId())) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT, "Donor profile already exists");
        }

        Donor donor = new Donor();
        donor.setId(user.getUserId());
        donor.setEmail(user.getEmail());

        updateFields(donor, request);
        return donorRepository.save(donor);
    }

    public Donor getMyProfile() {
        Long userId = currentUserService.getCurrentUser().getUserId();

        return donorRepository.findById(userId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Donor profile not found"));
    }

    public Donor updateProfile(DonorProfileRequest request) {
        Donor donor = getMyProfile();
        updateFields(donor, request);
        return donorRepository.save(donor);
    }

    public Donor toggleAvailability() {
        Donor donor = getMyProfile();
        donor.setAvailable(!donor.isAvailable());
        return donorRepository.save(donor);
    }

    private void updateFields(Donor donor, DonorProfileRequest request) {
        donor.setFirstName(request.getFirstName());
        donor.setLastName(request.getLastName());
        donor.setPhone(request.getPhone());
        donor.setSex(request.getSex());
        donor.setBirthDate(request.getBirthDate());
        donor.setWeightKg(request.getWeightKg());
        donor.setBloodType(request.getBloodType());
        donor.setCity(request.getCity());
        donor.setLat(request.getLat());
        donor.setLng(request.getLng());
    }
}