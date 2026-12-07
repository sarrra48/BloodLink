package tn.tp.dev.donor;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@SpringBootApplication(scanBasePackages = "tn.tp.dev")
public class DonorServiceApplication {
    public static void main(String[] args) {
        SpringApplication.run(DonorServiceApplication.class, args);
    }
}
