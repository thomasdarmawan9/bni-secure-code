package id.training.bni.sesi2.auth;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

record LoginRequest(
    @NotBlank @Size(max = 40) @Pattern(regexp = "[A-Za-z0-9]+") String username,
    @NotBlank @Size(max = 72) @Pattern(regexp = "\\S+") String password
) {}
