package id.training.bni.sesi2.auth;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Base64;
import java.util.HexFormat;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.stereotype.Service;

@Service
class AuthService {
    private static final Duration ACCESS_TTL = Duration.ofMinutes(10);
    private static final Duration REFRESH_TTL = Duration.ofHours(1);
    private final AccountLookup accounts;
    private final PasswordEncoder passwords;
    private final JwtEncoder jwtEncoder;
    private final Clock clock;
    private final String dummyHash;
    private final SecureRandom random = new SecureRandom();
    private final Map<String, RefreshGrant> refreshGrants = new ConcurrentHashMap<>();

    AuthService(AccountLookup accounts, PasswordEncoder passwords, JwtEncoder jwtEncoder, Clock clock) {
        this.accounts = accounts;
        this.passwords = passwords;
        this.jwtEncoder = jwtEncoder;
        this.clock = clock;
        this.dummyHash = passwords.encode(UUID.randomUUID().toString());
    }

    TokenResponse login(LoginRequest request) {
        if (request.password().getBytes(StandardCharsets.UTF_8).length > 72) {
            throw invalidCredentials();
        }
        var account = accounts.findByUsername(request.username());
        String hash = account.map(AccountLookup.Account::passwordHash).orElse(dummyHash);
        if (!passwords.matches(request.password(), hash) || account.isEmpty()) {
            throw invalidCredentials();
        }
        return issue(account.orElseThrow());
    }

    TokenResponse refresh(String refreshToken) {
        RefreshGrant grant = refreshGrants.remove(digest(refreshToken));
        if (grant == null || !grant.expiresAt().isAfter(clock.instant())) {
            throw invalidCredentials();
        }
        return issue(accounts.findById(grant.userId()).orElseThrow(AuthService::invalidCredentials));
    }

    private TokenResponse issue(AccountLookup.Account account) {
        Instant now = clock.instant();
        var claims = JwtClaimsSet.builder()
            .issuer(ApiSecurity.ISSUER)
            .audience(List.of(ApiSecurity.AUDIENCE))
            .subject(Long.toString(account.id()))
            .issuedAt(now)
            .expiresAt(now.plus(ACCESS_TTL))
            .claim("roles", List.of(account.role()))
            .build();
        String access = jwtEncoder.encode(JwtEncoderParameters.from(claims)).getTokenValue();
        byte[] bytes = new byte[32];
        random.nextBytes(bytes);
        String refresh = Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);

        refreshGrants.values().removeIf(grant -> !grant.expiresAt().isAfter(now));
        refreshGrants.put(digest(refresh), new RefreshGrant(account.id(), now.plus(REFRESH_TTL)));
        return new TokenResponse(access, refresh, ACCESS_TTL.toSeconds(), "Bearer");
    }

    private static String digest(String token) {
        try {
            byte[] hash = MessageDigest.getInstance("SHA-256").digest(token.getBytes(StandardCharsets.US_ASCII));
            return HexFormat.of().formatHex(hash);
        } catch (NoSuchAlgorithmException unavailable) {
            throw new IllegalStateException("SHA-256 tidak tersedia.", unavailable);
        }
    }

    private static BadCredentialsException invalidCredentials() {
        return new BadCredentialsException("Kredensial tidak valid.");
    }

    private record RefreshGrant(long userId, Instant expiresAt) {}

    record TokenResponse(String accessToken, String refreshToken, long expiresIn, String tokenType) {}
}
