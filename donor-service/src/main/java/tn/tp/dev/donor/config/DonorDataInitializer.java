package tn.tp.dev.donor.config;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

import tn.tp.dev.donor.entity.BloodType;
import tn.tp.dev.donor.entity.Donor;
import tn.tp.dev.donor.entity.Sex;
import tn.tp.dev.donor.repository.DonorRepository;

@Component
public class DonorDataInitializer implements CommandLineRunner {

    private final DonorRepository donorRepository;

    public DonorDataInitializer(DonorRepository donorRepository) {
        this.donorRepository = donorRepository;
    }

    @Override
    public void run(String... args) {

        if (donorRepository.count() > 0) {
            return;
        }

        List<Donor> donors = new ArrayList<>();

        // Demo donor 1: Sami
        donors.add(createDonor(
                4L, "Sami", "Ben Ali", "donor1@bloodlink.tn",
                Sex.MALE, LocalDate.of(1995, 3, 10),
                70.0, BloodType.A_NEG,
                36.8300, 10.2300, null
        ));

        // Demo donor 2: Ines
        donors.add(createDonor(
                5L, "Ines", "Trabelsi", "donor2@bloodlink.tn",
                Sex.FEMALE, LocalDate.of(1998, 7, 22),
                58.0, BloodType.O_NEG,
                36.7000, 10.4900, null
        ));

        // Demo donor 3: Karim
        donors.add(createDonor(
                6L, "Karim", "Haddad", "donor3@bloodlink.tn",
                Sex.MALE, LocalDate.of(1990, 11, 5),
                80.0, BloodType.A_NEG,
                36.8200, 10.2000,
                LocalDateTime.now().minusDays(20)
        ));

        // 25 additional donors: IDs 100 to 124
        BloodType[] types = {
                BloodType.A_POS, BloodType.B_POS, BloodType.B_NEG,
                BloodType.AB_POS, BloodType.AB_NEG, BloodType.O_POS
        };

        for (int i = 0; i < 25; i++) {

            Sex sex = (i % 2 == 0) ? Sex.MALE : Sex.FEMALE;

            LocalDate birthDate = LocalDate.of(
                    1985 + (i % 18),
                    1 + (i % 12),
                    5 + (i % 20)
            );

            LocalDateTime lastDonation =
                    (i % 3 == 0)
                            ? LocalDateTime.now().minusDays(150)
                            : null;

            donors.add(createDonor(
                    100L + i,
                    "Donor" + (i + 1),
                    "Test",
                    "donor" + (i + 100) + "@bloodlink.tn",
                    sex,
                    birthDate,
                    55.0 + (i % 40),
                    types[i % types.length],
                    36.70 + (i % 20) * 0.01,
                    10.00 + (i % 30) * 0.01,
                    lastDonation
            ));
        }

        donorRepository.saveAll(donors);

        System.out.println("BloodLink donor demo data initialized.");
    }

    private Donor createDonor(
            Long id,
            String firstName,
            String lastName,
            String email,
            Sex sex,
            LocalDate birthDate,
            Double weightKg,
            BloodType bloodType,
            Double lat,
            Double lng,
            LocalDateTime lastDonationAt) {

        Donor donor = new Donor();

        donor.setId(id);
        donor.setFirstName(firstName);
        donor.setLastName(lastName);
        donor.setEmail(email);
        donor.setPhone("20000000");
        donor.setSex(sex);
        donor.setBirthDate(birthDate);
        donor.setWeightKg(weightKg);
        donor.setBloodType(bloodType);
        donor.setCity("Tunis");
        donor.setLat(lat);
        donor.setLng(lng);
        donor.setAvailable(true);
        donor.setLastDonationAt(lastDonationAt);

        return donor;
    }
}