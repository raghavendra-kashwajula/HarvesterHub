package com.harvesterhub.service;

import com.harvesterhub.audit.AuditService;
import com.harvesterhub.entity.Business;
import com.harvesterhub.entity.Role;
import com.harvesterhub.entity.User;
import com.harvesterhub.entity.UserProfile;
import com.harvesterhub.entity.enums.RoleName;
import com.harvesterhub.exception.BusinessRuleException;
import com.harvesterhub.repository.BusinessRepository;
import com.harvesterhub.repository.RoleRepository;
import com.harvesterhub.repository.UserProfileRepository;
import com.harvesterhub.repository.UserRepository;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.time.LocalDate;
import java.util.Set;

@Service
public class AccountService {

    private static final Set<RoleName> SELF_REGISTRABLE_ROLES = Set.of(
            RoleName.OWNER, RoleName.PARTNER, RoleName.DRIVER
    );

    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final UserProfileRepository userProfileRepository;
    private final BusinessRepository businessRepository;
    private final PasswordEncoder passwordEncoder;
    private final AuditService auditService;

    public AccountService(UserRepository userRepository,
                          RoleRepository roleRepository,
                          UserProfileRepository userProfileRepository,
                          BusinessRepository businessRepository,
                          PasswordEncoder passwordEncoder,
                          AuditService auditService) {
        this.userRepository = userRepository;
        this.roleRepository = roleRepository;
        this.userProfileRepository = userProfileRepository;
        this.businessRepository = businessRepository;
        this.passwordEncoder = passwordEncoder;
        this.auditService = auditService;
    }

    @Transactional
    public User register(String fullName, String email, String phone, String rawPassword,
                         String requestedRole, String businessName) {
        String normalizedEmail = email == null ? "" : email.trim().toLowerCase();
        if (normalizedEmail.isBlank() || !normalizedEmail.contains("@")) {
            throw new BusinessRuleException("Please provide a valid email address.");
        }
        if (rawPassword == null || rawPassword.length() < 8) {
            throw new BusinessRuleException("Password must be at least 8 characters.");
        }
        if (userRepository.existsByEmailIgnoreCase(normalizedEmail)) {
            throw new BusinessRuleException("An account with this email already exists.");
        }

        // Strict server-side role allow-list: NEVER allow self-registration as ADMIN
        RoleName roleName;
        try {
            roleName = RoleName.valueOf(requestedRole == null ? "OWNER" : requestedRole.trim().toUpperCase());
        } catch (IllegalArgumentException e) {
            throw new BusinessRuleException("Invalid account type selected.");
        }
        if (!SELF_REGISTRABLE_ROLES.contains(roleName)) {
            throw new BusinessRuleException("Self-registration is not allowed for privileged roles.");
        }

        Role role = roleRepository.findByName(roleName)
                .orElseGet(() -> roleRepository.save(new Role(roleName)));

        User user = new User();
        user.setFullName(fullName.trim());
        user.setEmail(normalizedEmail);
        user.setPhone(phone != null ? phone.trim() : null);
        user.setPasswordHash(passwordEncoder.encode(rawPassword));
        user.setEnabled(true);
        user.setPreferredRole(roleName.name());
        user.getRoles().add(role);
        user = userRepository.save(user);

        UserProfile profile = new UserProfile();
        profile.setUser(user);
        userProfileRepository.save(profile);

        Business createdBusiness = null;
        if (roleName == RoleName.OWNER) {
            Business biz = new Business();
            biz.setOwner(user);
            biz.setName(businessName != null && !businessName.isBlank()
                    ? businessName.trim()
                    : fullName.trim() + " Harvester Services");
            biz.setContactPhone(user.getPhone());
            biz.setFinancialYearStartMonth(4);
            biz.setFuelAccountingMode("WEIGHTED_AVERAGE");
            biz.setStatus("ACTIVE");
            createdBusiness = businessRepository.save(biz);
        }

        auditService.record(
                createdBusiness != null ? createdBusiness.getId() : null,
                user, "USER_REGISTERED", "User", user.getId(),
                "Self-registration as " + roleName.name(),
                "email=" + normalizedEmail + ", role=" + roleName.name()
        );
        return user;
    }

    public Business getOrCreatePrimaryBusiness(User owner) {
        return businessRepository.findFirstByOwnerIdOrderByCreatedAtAsc(owner.getId())
                .orElseGet(() -> {
                    Business biz = new Business();
                    biz.setOwner(owner);
                    biz.setName(owner.getFullName() + " Harvester Services");
                    biz.setContactPhone(owner.getPhone());
                    return businessRepository.save(biz);
                });
    }

    public UserProfile getOrCreateProfile(User user) {
        return userProfileRepository.findByUserId(user.getId())
                .orElseGet(() -> {
                    UserProfile p = new UserProfile();
                    p.setUser(user);
                    return userProfileRepository.save(p);
                });
    }

    @Transactional
    public void updateProfile(User user, String fullName, String phone, String address,
                              String village, String district, String state,
                              String licenseNumber, LocalDate licenseExpiry,
                              String emergencyContact, String bio) {
        user.setFullName(fullName.trim());
        user.setPhone(phone != null ? phone.trim() : null);
        userRepository.save(user);

        UserProfile p = getOrCreateProfile(user);
        p.setAddress(address);
        p.setVillage(village);
        p.setDistrict(district);
        p.setState(state);
        p.setLicenseNumber(licenseNumber);
        p.setLicenseExpiry(licenseExpiry);
        p.setEmergencyContact(emergencyContact);
        p.setBio(bio);
        userProfileRepository.save(p);

        auditService.record(null, user, "PROFILE_UPDATED", "UserProfile", p.getId(),
                "Updated personal profile", "fullName=" + user.getFullName());
    }

    @Transactional
    public Business updateBusinessSettings(Business biz, User actor, String name, String registrationNo,
                                           String village, String district, String state,
                                           String contactPhone, int fyStartMonth) {
        String prev = "name=" + biz.getName() + ", village=" + biz.getVillage();
        biz.setName(name.trim());
        biz.setRegistrationNo(registrationNo);
        biz.setVillage(village);
        biz.setDistrict(district);
        biz.setState(state);
        biz.setContactPhone(contactPhone);
        biz.setFinancialYearStartMonth(Math.min(12, Math.max(1, fyStartMonth)));
        Business saved = businessRepository.save(biz);

        auditService.record(saved.getId(), actor, "BUSINESS_UPDATED", "Business", saved.getId(),
                "Updated business settings", prev,
                "name=" + saved.getName() + ", village=" + saved.getVillage(), null);
        return saved;
    }

    @Transactional
    public void ensurePartnerRole(User user) {
        if (!user.hasRole(RoleName.PARTNER)) {
            Role role = roleRepository.findByName(RoleName.PARTNER)
                    .orElseGet(() -> roleRepository.save(new Role(RoleName.PARTNER)));
            user.getRoles().add(role);
            userRepository.save(user);
        }
    }
}
