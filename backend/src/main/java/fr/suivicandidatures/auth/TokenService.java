package fr.suivicandidatures.auth;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.stereotype.Service;

/** Crée les jetons JWT signés que le client renvoie à chaque requête. */
@Service
public class TokenService {

    private final JwtEncoder encoder;
    private final Duration validity;
    private final Clock clock;

    public TokenService(JwtEncoder encoder, @Value("${app.jwt.validity}") Duration validity, Clock clock) {
        this.encoder = encoder;
        this.validity = validity;
        this.clock = clock;
    }

    public String createToken(User user) {
        Instant now = clock.instant();
        JwtClaimsSet claims = JwtClaimsSet.builder()
                .subject(user.getId().toString())
                .issuedAt(now)
                .expiresAt(now.plus(validity))
                .build();
        JwsHeader header = JwsHeader.with(MacAlgorithm.HS256).build();
        return encoder.encode(JwtEncoderParameters.from(header, claims)).getTokenValue();
    }
}
