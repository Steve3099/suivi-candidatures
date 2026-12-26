package fr.suivicandidatures.auth;

import java.time.Clock;
import java.util.Locale;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

@Service
public class AuthService {

    private final UserRepository users;
    private final PasswordEncoder passwordEncoder;
    private final AuthenticationManager authenticationManager;
    private final TokenService tokenService;
    private final Clock clock;

    public AuthService(UserRepository users, PasswordEncoder passwordEncoder,
            AuthenticationManager authenticationManager, TokenService tokenService, Clock clock) {
        this.users = users;
        this.passwordEncoder = passwordEncoder;
        this.authenticationManager = authenticationManager;
        this.tokenService = tokenService;
        this.clock = clock;
    }

    public AuthResponse register(RegisterRequest request) {
        String email = normalize(request.email());
        if (users.existsByEmail(email)) {
            throw new EmailAlreadyUsedException();
        }
        try {
            User user = users.save(new User(email, passwordEncoder.encode(request.password()), clock.instant()));
            return toResponse(user);
        } catch (DataIntegrityViolationException e) {
            // Deux inscriptions simultanées : la contrainte UNIQUE de la base tranche.
            throw new EmailAlreadyUsedException();
        }
    }

    public AuthResponse login(LoginRequest request) {
        String email = normalize(request.email());
        // Lève une AuthenticationException si l'e-mail ou le mot de passe est faux.
        authenticationManager.authenticate(
                UsernamePasswordAuthenticationToken.unauthenticated(email, request.password()));
        return toResponse(users.findByEmail(email).orElseThrow());
    }

    private AuthResponse toResponse(User user) {
        return new AuthResponse(tokenService.createToken(user), user.getEmail());
    }

    private static String normalize(String email) {
        return email.trim().toLowerCase(Locale.ROOT);
    }
}
