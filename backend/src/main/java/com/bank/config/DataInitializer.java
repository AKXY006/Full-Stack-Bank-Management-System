package com.bank.config;

import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import com.bank.entity.Address;
import com.bank.entity.AppUser;
import com.bank.entity.Bank;
import com.bank.entity.Role;
import com.bank.entity.UserStatus;
import com.bank.repository.AppUserRepository;
import com.bank.repository.BankRepository;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Slf4j
@Component
@RequiredArgsConstructor
public class DataInitializer implements ApplicationRunner {

    private final BootstrapProperties bootstrapProperties;
    private final AppUserRepository userRepository;
    private final BankRepository bankRepository;
    private final PasswordEncoder passwordEncoder;

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        seedAdministrator();
        if (bootstrapProperties.seedDemoData()) {
            seedDemoBranches();
        }
    }

    private void seedAdministrator() {
        String email = trimToNull(bootstrapProperties.adminEmail());
        String password = bootstrapProperties.adminPassword();
        if (email == null || password == null || password.isBlank()) {
            log.warn("Skipping administrator bootstrap because APP_ADMIN_EMAIL or APP_ADMIN_PASSWORD is not configured");
            return;
        }

        userRepository.findByEmailIgnoreCase(email).ifPresentOrElse(
                existing -> {
                    if (existing.getRole() != Role.ADMIN) {
                        log.warn("Bootstrap administrator {} already exists with role {}", email, existing.getRole());
                    }
                },
                () -> {
                    AppUser admin = new AppUser();
                    admin.setFullName("Bankly Administrator");
                    admin.setEmail(email.toLowerCase());
                    admin.setPasswordHash(passwordEncoder.encode(password));
                    admin.setRole(Role.ADMIN);
                    admin.setStatus(UserStatus.ACTIVE);
                    admin.setTokenVersion(0);
                    userRepository.save(admin);
                    log.warn("Created bootstrap administrator {}. Change the default password before deployment.", email);
                }
        );
    }

    private void seedDemoBranches() {
        if (bankRepository.count() > 0) {
            return;
        }

        createBranch(
                "Bankly Bank",
                "BNKL0000001",
                "Mumbai Central",
                "9800000001",
                "hello.mumbai@bankly.local",
                "12 Marine Drive",
                "Mumbai",
                "Maharashtra",
                "400001"
        );
        createBranch(
                "Bankly Bank",
                "BNKL0000002",
                "Bengaluru Tech Park",
                "9800000002",
                "hello.bengaluru@bankly.local",
                "88 Outer Ring Road",
                "Bengaluru",
                "Karnataka",
                "560103"
        );
        log.info("Seeded demo bank branches");
    }

    private void createBranch(
            String bankName,
            String ifscCode,
            String branchName,
            String contactNumber,
            String email,
            String street,
            String city,
            String state,
            String pincode
    ) {
        if (bankRepository.existsByIfscCodeIgnoreCase(ifscCode)) {
            return;
        }
        Address address = new Address();
        address.setStreet(street);
        address.setCity(city);
        address.setState(state);
        address.setPincode(pincode);

        Bank bank = new Bank();
        bank.setBankName(bankName);
        bank.setIfscCode(ifscCode);
        bank.setBranchName(branchName);
        bank.setContactNumber(contactNumber);
        bank.setEmail(email);
        bank.setActive(true);
        bank.setAddress(address);
        bankRepository.save(bank);
    }

    private static String trimToNull(String value) {
        if (value == null) {
            return null;
        }
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }
}
