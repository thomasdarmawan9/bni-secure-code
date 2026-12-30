package id.training.bni.sesi2.auth;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;

import org.springframework.http.CacheControl;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

@RestController
class AuthController {
    private final AuthService auth;

    AuthController(AuthService auth) {
        this.auth = auth;
    }

    @PostMapping(path = "/login", consumes = MediaType.APPLICATION_JSON_VALUE)
    ResponseEntity<AuthService.TokenResponse> login(@Valid @RequestBody LoginRequest input) {
        return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(auth.login(input));
    }

    @PostMapping(path = "/refresh-token", consumes = MediaType.APPLICATION_JSON_VALUE)
    ResponseEntity<AuthService.TokenResponse> refresh(@Valid @RequestBody RefreshRequest input) {
        return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(auth.refresh(input.refreshToken()));
    }

    record RefreshRequest(@NotBlank @Pattern(regexp = "[A-Za-z0-9_-]{43}") String refreshToken) {}
}
