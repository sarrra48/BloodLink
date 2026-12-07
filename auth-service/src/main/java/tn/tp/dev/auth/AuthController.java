package tn.tp.dev.auth;

import jakarta.validation.Valid;
import tn.tp.dev.auth.dto.*;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final AuthService authService;

    public AuthController(AuthService authService) {
        this.authService = authService;
    }


    @PostMapping("/register/donor")
    public ResponseEntity<UserResponse> registerDonor(
            @Valid @RequestBody RegisterDonorRequest request
    ) {
        User user = authService.registerDonor(request);

        UserResponse response = new UserResponse(
                user.getId(),
                user.getName(),
                user.getEmail(),
                user.getRole().name(),
                user.getStatus().name()
        );

        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    // Register hospital
    @PostMapping("/register/hospital")
    public ResponseEntity<UserResponse> registerHospital(
            @Valid @RequestBody RegisterHospitalRequest request
    ) {
        User user = authService.registerHospital(request);

        UserResponse response = new UserResponse(
                user.getId(),
                user.getName(),
                user.getEmail(),
                user.getRole().name(),
                user.getStatus().name()
        );

        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    // Login
    @PostMapping("/login")
    public ResponseEntity<LoginResponse> login(
            @Valid @RequestBody LoginRequest request
    ) {
        return ResponseEntity.ok(authService.login(request));
    }
}