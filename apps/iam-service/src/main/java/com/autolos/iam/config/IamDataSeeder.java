package com.autolos.iam.config;

import com.autolos.contracts.roles.UserRoles;
import com.autolos.iam.domain.UserAccountDocument;
import com.autolos.iam.repository.UserAccountRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
@RequiredArgsConstructor
@Slf4j
public class IamDataSeeder implements CommandLineRunner {

    private final UserAccountRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    @Value("${seed.password}")
    private String seedPassword;

    @Override
    public void run(String... args) {

        // New: dealer ops user
        seedIfMissing("USR-DEALER-OPS-1", "dealer.abcd@apexauto.com", "Maurice Williams (Ops)",
            List.of(UserRoles.ROLE_DEALER_OPS), "DLR-RJ-c5bbecd6-9", "RT-02");

        // New: admin user
        seedIfMissing("USR-ADMIN-02", "james.wilkins@apexauto.com", "James Wilkins",
            List.of(UserRoles.ROLE_ADMIN), null, null);

        seedIfMissing("USR-DEALER-01", "dealer.fi@apexauto.com", "Apex F&I Manager",
            List.of("DEALER_FI", "DEALER_SALES"), "DLR-APEX-001", "ROOF-HYD-01");

        seedIfMissing("USR-UW-01", "uw@autolos.com", "Sarah Jenkins (UW)",
            List.of("UNDERWRITER"), null, null);

        seedIfMissing("USR-SRUW-01", "senior.uw@autolos.com", "Marcus Vance (Senior UW)",
            List.of("SENIOR_UW", "UNDERWRITER"), null, null);

        seedIfMissing("USR-FUNDER-01", "funder@autolos.com", "Priya Nair (Funding Ops)",
            List.of("FUNDER_OPS"), null, null);

        seedIfMissing("USR-ADMIN-01", "admin@autolos.com", "System Administrator",
            List.of("SYSTEM_ADMIN"), null, null);
    }

    private void seedIfMissing(String id, String email, String name, List<String> roles, String dealerId, String rooftopId) {
        if (userRepository.existsByEmailIgnoreCase(email)) {
            return;
        }
        userRepository.save(UserAccountDocument.builder()
            .userId(id)
            .email(email)
            .passwordHash(passwordEncoder.encode(seedPassword))
            .fullName(name)
            .roles(roles)
            .dealerId(dealerId)
            .rooftopId(rooftopId)
            .active(true)
            .build());
        log.info("Seeded IAM dev account: {} ({})", email, roles);
    }
}
