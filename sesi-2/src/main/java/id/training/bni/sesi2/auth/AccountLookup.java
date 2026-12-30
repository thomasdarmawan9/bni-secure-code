package id.training.bni.sesi2.auth;

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Optional;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

@Repository
public class AccountLookup implements ApplicationRunner {
    private final JdbcClient jdbcClient;
    private final PasswordEncoder encoder;
    private final String alicePassword;
    private final String bobPassword;
    private final String adminPassword;

    AccountLookup(JdbcClient jdbcClient, PasswordEncoder encoder,
            @Value("${S2_ALICE_PASSWORD}") String alicePassword,
            @Value("${S2_BOB_PASSWORD}") String bobPassword,
            @Value("${S2_ADMIN_PASSWORD}") String adminPassword) {
        this.jdbcClient = jdbcClient;
        this.encoder = encoder;
        this.alicePassword = alicePassword;
        this.bobPassword = bobPassword;
        this.adminPassword = adminPassword;
    }

    Optional<Account> findByUsername(String username) {
        return jdbcClient.sql("""
                SELECT id, username, password_hash, role
                FROM users
                WHERE username = :username
                """)
            .param("username", username)
            .query(Account.class)
            .optional();
    }

    Optional<Account> findById(long id) {
        return jdbcClient.sql("SELECT id, username, password_hash, role FROM users WHERE id = :id")
            .param("id", id)
            .query(Account.class)
            .optional();
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        var passwords = List.of(alicePassword, bobPassword, adminPassword);
        if (passwords.stream().distinct().count() != passwords.size()
                || passwords.stream().anyMatch(p -> p.length() < 12
                    || p.getBytes(StandardCharsets.UTF_8).length > 72 || !p.matches("\\S+"))) {
            throw new IllegalArgumentException("Gunakan tiga password demo berbeda, tanpa spasi, dengan 12 karakter hingga 72 byte.");
        }
        add("alice", alicePassword, "CUSTOMER");
        add("bob", bobPassword, "CUSTOMER");
        add("admin", adminPassword, "ADMINISTRATOR");
    }

    private void add(String username, String password, String role) {
        jdbcClient.sql("""
                INSERT INTO users (username, password_hash, role)
                VALUES (:username, :passwordHash, :role)
                """)
            .param("username", username)
            .param("passwordHash", encoder.encode(password))
            .param("role", role)
            .update();
    }

    record Account(long id, String username, String passwordHash, String role) {}
}
