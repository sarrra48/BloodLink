package tn.tp.dev.auth;

import tn.tp.dev.common.error.ConflictException;
import tn.tp.dev.common.error.UnauthorizedException;
import tn.tp.dev.auth.dto.LoginRequest;
import tn.tp.dev.auth.dto.LoginResponse;
import tn.tp.dev.auth.dto.RegisterDonorRequest;
import tn.tp.dev.auth.dto.RegisterHospitalRequest;

import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

@Service
public class AuthService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;

    public AuthService(
            UserRepository userRepository,
            PasswordEncoder passwordEncoder,
            JwtService jwtService
    ) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
    }

    // Register a donor
    public User registerDonor(RegisterDonorRequest request) {

        if (userRepository.existsByEmail(request.getEmail())) {
            throw new ConflictException("Email already exists");
        }

        User user = new User();

        user.setName(request.getName());
        user.setEmail(request.getEmail());
        user.setPassword(passwordEncoder.encode(request.getPassword()));
        user.setRole(Role.DONOR);
        user.setStatus(AccountStatus.ACTIVE);

        return userRepository.save(user);
    }

    // Register a hospital
    public User registerHospital(RegisterHospitalRequest request) {

        if (userRepository.existsByEmail(request.getEmail())) {
            throw new ConflictException("Email already exists");
        }

        User user = new User();

        user.setName(request.getName());
        user.setEmail(request.getEmail());
        user.setPassword(passwordEncoder.encode(request.getPassword()));
        user.setRole(Role.HOSPITAL);
        user.setStatus(AccountStatus.PENDING);
        user.setCity(request.getCity());
        user.setLat(request.getLat());
        user.setLng(request.getLng());

        return userRepository.save(user);
    }

    // Login
    public LoginResponse login(LoginRequest request) {

        User user = userRepository.findByEmail(request.getEmail())
                .orElseThrow(() ->
                        new IllegalArgumentException("Invalid email or password")
                );

        if (!passwordEncoder.matches(
                request.getPassword(),
                user.getPassword()
        )) {
            throw new UnauthorizedException("Invalid email or password");
        }

        String token = jwtService.generateToken(user);

        return new LoginResponse(
                token,
                user.getId(),
                user.getRole().name(),
                user.getStatus().name(),
                user.getName()
        );
    }
}