package id.training.bni.sesi1;

import java.nio.charset.StandardCharsets;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.crypto.factory.PasswordEncoderFactories;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.provisioning.InMemoryUserDetailsManager;
import org.springframework.security.web.SecurityFilterChain;

@Configuration
class WebSecurity {
    @Bean
    SecurityFilterChain browserSecurity(HttpSecurity http) throws Exception {
        return http
            .authorizeHttpRequests(rules -> rules
                .requestMatchers("/actuator/health", "/error").permitAll()
                .requestMatchers("/admin").hasRole("ADMIN")
                .anyRequest().hasAnyRole("MEMBER", "ADMIN"))
            // CSRF protection remains enabled for form login and session cookies.
            .formLogin(form -> form.defaultSuccessUrl("/", true))
            .sessionManagement(sessions -> sessions.sessionFixation().changeSessionId())
            .logout(logout -> logout.logoutSuccessUrl("/login?logout"))
            .headers(headers -> headers.contentSecurityPolicy(csp ->
                csp.policyDirectives("default-src 'none'; form-action 'self'; frame-ancestors 'none'; base-uri 'none'")))
            .build();
    }

    @Bean
    PasswordEncoder passwordEncoder() {
        return PasswordEncoderFactories.createDelegatingPasswordEncoder();
    }

    @Bean
    InMemoryUserDetailsManager demoUsers(
            PasswordEncoder encoder,
            @Value("${S1_MEMBER_PASSWORD}") String memberPassword,
            @Value("${S1_ADMIN_PASSWORD}") String adminPassword) {
        if (memberPassword.equals(adminPassword)) {
            throw new IllegalArgumentException("Gunakan password demo yang berbeda untuk member dan admin.");
        }
        return new InMemoryUserDetailsManager(
            account(encoder, "member", memberPassword, "MEMBER"),
            account(encoder, "admin", adminPassword, "ADMIN")
        );
    }

    private UserDetails account(PasswordEncoder encoder, String username, String password, String role) {
        if (password.isBlank() || password.length() < 12
                || password.getBytes(StandardCharsets.UTF_8).length > 72) {
            throw new IllegalArgumentException("Password demo harus memiliki minimal 12 karakter dan maksimal 72 byte.");
        }
        return User.withUsername(username).password(encoder.encode(password)).roles(role).build();
    }
}
