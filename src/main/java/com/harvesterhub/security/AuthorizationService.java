package com.harvesterhub.security;

import com.harvesterhub.entity.Business;
import com.harvesterhub.entity.Partnership;
import com.harvesterhub.entity.User;
import com.harvesterhub.entity.enums.RoleName;
import com.harvesterhub.exception.ResourceNotFoundException;
import com.harvesterhub.repository.BusinessRepository;
import com.harvesterhub.repository.PartnershipMemberRepository;
import com.harvesterhub.repository.PartnershipRepository;
import com.harvesterhub.repository.UserRepository;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;

/**
 * Central resource-level authorization guard invoked by services and controllers.
 */
@Service
public class AuthorizationService {

    private final UserRepository userRepository;
    private final BusinessRepository businessRepository;
    private final PartnershipRepository partnershipRepository;
    private final PartnershipMemberRepository partnershipMemberRepository;

    public AuthorizationService(UserRepository userRepository,
                                BusinessRepository businessRepository,
                                PartnershipRepository partnershipRepository,
                                PartnershipMemberRepository partnershipMemberRepository) {
        this.userRepository = userRepository;
        this.businessRepository = businessRepository;
        this.partnershipRepository = partnershipRepository;
        this.partnershipMemberRepository = partnershipMemberRepository;
    }

    public User getCurrentUser() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !auth.isAuthenticated() || !(auth.getPrincipal() instanceof CustomUserDetails principal)) {
            throw new AccessDeniedException("Authentication required");
        }
        return userRepository.findById(principal.getId())
                .orElseThrow(() -> new AccessDeniedException("Authenticated account not found"));
    }

    public Long getCurrentUserId() {
        return getCurrentUser().getId();
    }

    public boolean isAdmin(User user) {
        return user.hasRole(RoleName.ADMIN);
    }

    public Business requireOwnerBusinessAccess(Long businessId, User user) {
        Business business = businessRepository.findById(businessId)
                .orElseThrow(() -> new ResourceNotFoundException("Business not found"));
        if (!isAdmin(user) && !business.getOwner().getId().equals(user.getId())) {
            throw new AccessDeniedException("You do not have owner access to this business");
        }
        return business;
    }

    public Business requireBusinessReadAccess(Long businessId, User user) {
        Business business = businessRepository.findById(businessId)
                .orElseThrow(() -> new ResourceNotFoundException("Business not found"));
        if (isAdmin(user) || business.getOwner().getId().equals(user.getId())) {
            return business;
        }
        // Check if active partner of any partnership under this business
        boolean isPartner = partnershipRepository.findByBusinessIdOrderByCreatedAtDesc(businessId).stream()
                .anyMatch(p -> partnershipMemberRepository.existsByPartnershipIdAndUserIdAndStatus(p.getId(), user.getId(), "ACTIVE"));
        if (!isPartner) {
            throw new AccessDeniedException("You do not have access to this business");
        }
        return business;
    }

    public Partnership requirePartnershipAccess(Long partnershipId, User user) {
        Partnership partnership = partnershipRepository.findById(partnershipId)
                .orElseThrow(() -> new ResourceNotFoundException("Partnership not found"));
        if (isAdmin(user) || partnership.getBusiness().getOwner().getId().equals(user.getId())) {
            return partnership;
        }
        boolean activeMember = partnershipMemberRepository
                .existsByPartnershipIdAndUserIdAndStatus(partnershipId, user.getId(), "ACTIVE");
        if (!activeMember) {
            throw new AccessDeniedException("You are not an active member of this partnership");
        }
        return partnership;
    }

    public void requireBusinessOwnerOnly(Business business, User user) {
        if (!isAdmin(user) && !business.getOwner().getId().equals(user.getId())) {
            throw new AccessDeniedException("Only the business owner can perform this action");
        }
    }
}
