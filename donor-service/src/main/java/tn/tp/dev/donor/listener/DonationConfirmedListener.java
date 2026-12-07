package tn.tp.dev.donor.listener;

import java.time.OffsetDateTime;
import java.util.Map;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;
import tools.jackson.databind.json.JsonMapper;

import tn.tp.dev.donor.entity.BloodType;
import tn.tp.dev.donor.entity.Donation;
import tn.tp.dev.donor.entity.Donor;
import tn.tp.dev.donor.repository.DonationRepository;
import tn.tp.dev.donor.repository.DonorRepository;

@Component
public class DonationConfirmedListener {

    private static final Logger log = LoggerFactory.getLogger(DonationConfirmedListener.class);

    private final JsonMapper mapper = JsonMapper.builder().build();
    private final DonorRepository donorRepository;
    private final DonationRepository donationRepository;

    public DonationConfirmedListener(DonorRepository donorRepository,
                                     DonationRepository donationRepository) {
        this.donorRepository = donorRepository;
        this.donationRepository = donationRepository;
    }

    @KafkaListener(topics = "donations", groupId = "donor-service")
    @SuppressWarnings("unchecked")
    public void consumeDonationEvent(String message) {
        try {
            Map<String, Object> event = mapper.readValue(message, Map.class);

            if (!"DonationConfirmed".equals(event.get("eventType"))) {
                return;
            }

            Map<String, Object> payload = (Map<String, Object>) event.get("payload");
            Long donorId = ((Number) payload.get("donorId")).longValue();

            Donor donor = donorRepository.findById(donorId).orElse(null);
            if (donor == null) {
                log.warn("DonationConfirmed for unknown donor id {}: skipped", donorId);
                return;
            }

            OffsetDateTime donatedAt = OffsetDateTime.parse((String) payload.get("donatedAt"));

            Donation donation = new Donation();
            donation.setDonorId(donorId);
            donation.setRequestId(((Number) payload.get("requestId")).longValue());
            donation.setHospitalName((String) payload.get("hospitalName"));
            donation.setBloodType(BloodType.valueOf((String) payload.get("bloodType")));
            donation.setDonatedAt(donatedAt.toLocalDateTime());
            donationRepository.save(donation);

            donor.setLastDonationAt(donatedAt.toLocalDateTime());
            donorRepository.save(donor);

            log.info("Donation recorded for donor id {}", donorId);

        } catch (Exception e) {
            log.error("Failed to process donation event: {}", message, e);
        }
    }
}
