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
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AccountSecurityServiceTest {

    @Mock private UserRepository userRepository;
    @Mock private RoleRepository roleRepository;
    @Mock private UserProfileRepository userProfileRepository;
    @Mock private BusinessRepository businessRepository;
    @Mock private PasswordEncoder passwordEncoder;
    @Mock private AuditService auditService;

    @InjectMocks private AccountService accountService;

    @Test
    void blocksSelfRegistrationAsAdmin() {
        when(userRepository.existsByEmailIgnoreCase("hacker@example.com")).thenReturn(false);
        assertThrows(BusinessRuleException.class, () ->
                accountService.register("Attacker", "hacker@example.com", "9999999999",
                        "StrongPass123", "ADMIN", null));
        verify(userRepository, never()).save(any());
    }

    @Test
    void rejectsShortPassword() {
        assertThrows(BusinessRuleException.class, () ->
                accountService.register("User", "user@example.com", "9999999999",
                        "short", "OWNER", "Farm"));
    }

    @Test
    void hashesPasswordAndCreatesBusinessForOwner() {
        when(userRepository.existsByEmailIgnoreCase("ravi@example.com")).thenReturn(false);
        when(roleRepository.findByName(RoleName.OWNER)).thenReturn(Optional.of(new Role(RoleName.OWNER)));
        when(passwordEncoder.encode("StrongPass123")).thenReturn("$2a$10$hashedvalue");
        when(userRepository.save(any(User.class))).thenAnswer(inv -> inv.getArgument(0));
        when(userProfileRepository.save(any(UserProfile.class))).thenAnswer(inv -> inv.getArgument(0));
        when(businessRepository.save(any(Business.class))).thenAnswer(inv -> inv.getArgument(0));

        User created = accountService.register("Ravi Kumar", "ravi@example.com", "9876543210",
                "StrongPass123", "OWNER", "Ravi Harvesters");

        assertEquals("$2a$10$hashedvalue", created.getPasswordHash());
        assertNotEquals("StrongPass123", created.getPasswordHash());
        assertTrue(created.hasRole(RoleName.OWNER));
        assertFalse(created.hasRole(RoleName.ADMIN));
        verify(businessRepository, times(1)).save(any(Business.class));
    }
}
