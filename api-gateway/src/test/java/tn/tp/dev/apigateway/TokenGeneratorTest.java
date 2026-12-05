package tn.tp.dev.apigateway;

import org.junit.jupiter.api.Test;
import tn.tp.dev.apigateway.service.JwtService;

class TokenGeneratorTest {

    // Same dev secret as application.yml (section 13.3)
    private final JwtService jwt =
            new JwtService("bloodlink-dev-secret-key-change-me-2026-0123456789");

    @Test
    void printTokens() {
        // Accounts of section 13.8: id, email, role, status, name
        print("admin",        jwt.generateToken(1, "admin@bloodlink.tn",         "ADMIN",    "ACTIVE",  "Admin"));
        print("chu",          jwt.generateToken(2, "chu.tunis@bloodlink.tn",     "HOSPITAL", "ACTIVE",  "CHU Tunis"));
        print("clinique",     jwt.generateToken(3, "clinique.sfax@bloodlink.tn", "HOSPITAL", "PENDING", "Clinique Sfax"));
        print("sami",         jwt.generateToken(4, "donor1@bloodlink.tn",        "DONOR",    "ACTIVE",  "Sami"));
        print("ines",         jwt.generateToken(5, "donor2@bloodlink.tn",        "DONOR",    "ACTIVE",  "Ines"));
        print("karim",        jwt.generateToken(6, "donor3@bloodlink.tn",        "DONOR",    "ACTIVE",  "Karim"));
    }

    private void print(String name, String token) {
        System.out.println(name + "_token = " + token);
    }
}