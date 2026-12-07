package tn.tp.dev.auth;

import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.crypto.password.PasswordEncoder;

@Configuration
public class DataInitializer {

    @Bean
    CommandLineRunner initializeUsers(
            UserRepository userRepository,
            PasswordEncoder passwordEncoder) {
        return args -> {

            // Avoid inserting the demo accounts more than once
            if (userRepository.count() > 0) {
                return;
            }

            // 1. Admin
            saveUser(userRepository, passwordEncoder,
                    "Admin", "admin@bloodlink.tn", "admin123",
                    Role.ADMIN, AccountStatus.ACTIVE);

            // 2. CHU Tunis
            User chu = saveUser(userRepository, passwordEncoder,
                    "CHU Tunis", "chu.tunis@bloodlink.tn", "hospital123",
                    Role.HOSPITAL, AccountStatus.ACTIVE);

            chu.setCity("Tunis");
            chu.setLat(36.8065);
            chu.setLng(10.1815);
            userRepository.save(chu);

            // 3. Clinique Sfax
            User clinique = saveUser(userRepository, passwordEncoder,
                    "Clinique Sfax", "clinique.sfax@bloodlink.tn", "hospital123",
                    Role.HOSPITAL, AccountStatus.PENDING);

            clinique.setCity("Sfax");
            clinique.setLat(34.7406);
            clinique.setLng(10.7603);
            userRepository.save(clinique);

            // 4. Sami
            saveUser(userRepository, passwordEncoder,
                    "Sami", "donor1@bloodlink.tn", "donor123",
                    Role.DONOR, AccountStatus.ACTIVE);

            // 5. Ines
            saveUser(userRepository, passwordEncoder,
                    "Ines", "donor2@bloodlink.tn", "donor123",
                    Role.DONOR, AccountStatus.ACTIVE);

            // 6. Karim
            saveUser(userRepository, passwordEncoder,
                    "Karim", "donor3@bloodlink.tn", "donor123",
                    Role.DONOR, AccountStatus.ACTIVE);
        };
    }

    private User saveUser(
            UserRepository repository,
            PasswordEncoder encoder,
            String name,
            String email,
            String password,
            Role role,
            AccountStatus status
    ) {
        User user = new User();

        user.setName(name);
        user.setEmail(email);
        user.setPassword(encoder.encode(password));
        user.setRole(role);
        user.setStatus(status);

        return repository.save(user);
    }
}