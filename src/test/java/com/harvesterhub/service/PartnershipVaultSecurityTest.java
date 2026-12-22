package com.harvesterhub.service;

import com.harvesterhub.audit.AuditService;
import com.harvesterhub.entity.Approval;
import com.harvesterhub.entity.Business;
import com.harvesterhub.entity.Partnership;
import com.harvesterhub.entity.PartnershipChangeRequest;
import com.harvesterhub.entity.PartnershipInvitation;
import com.harvesterhub.entity.User;
import com.harvesterhub.entity.enums.ApprovalDecision;
import com.harvesterhub.entity.enums.ChangeRequestStatus;
import com.harvesterhub.entity.enums.InvitationStatus;
import com.harvesterhub.exception.BusinessRuleException;
import com.harvesterhub.repository.AgreementVersionRepository;
import com.harvesterhub.repository.ApprovalRepository;
import com.harvesterhub.repository.PartnershipChangeRequestRepository;
import com.harvesterhub.repository.PartnershipInvitationRepository;
import com.harvesterhub.repository.PartnershipMemberRepository;
import com.harvesterhub.repository.PartnershipRepository;
import com.harvesterhub.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class PartnershipVaultSecurityTest {

    @Mock private PartnershipRepository partnershipRepository;
    @Mock private PartnershipMemberRepository memberRepository;
    @Mock private AgreementVersionRepository agreementVersionRepository;
    @Mock private PartnershipInvitationRepository invitationRepository;
    @Mock private PartnershipChangeRequestRepository changeRequestRepository;
    @Mock private ApprovalRepository approvalRepository;
    @Mock private UserRepository userRepository;
    @Mock private AccountService accountService;
    @Mock private NotificationService notificationService;
    @Mock private AuditService auditService;

    @InjectMocks private PartnershipService partnershipService;

    @Test
    void blocksAcceptanceByWrongRecipientEmail() {
        String raw = "secret-token-123";
        PartnershipInvitation inv = new PartnershipInvitation();
        inv.setIntendedEmail("intended@example.com");
        inv.setStatus(InvitationStatus.PENDING);
        inv.setExpiresAt(Instant.now().plus(2, ChronoUnit.DAYS));
        inv.setTokenHash(PartnershipService.sha256Hex(raw));

        User wrongUser = new User();
        wrongUser.setEmail("someone-else@example.com");

        when(invitationRepository.findByTokenHash(PartnershipService.sha256Hex(raw))).thenReturn(Optional.of(inv));

        assertThrows(AccessDeniedException.class, () ->
                partnershipService.respondToInvitation(raw, wrongUser, true));
        assertEquals(InvitationStatus.PENDING, inv.getStatus());
    }

    @Test
    void rejectsExpiredInvitation() {
        String raw = "expired-token";
        PartnershipInvitation inv = new PartnershipInvitation();
        inv.setIntendedEmail("partner@example.com");
        inv.setStatus(InvitationStatus.PENDING);
        inv.setExpiresAt(Instant.now().minus(1, ChronoUnit.HOURS));
        inv.setTokenHash(PartnershipService.sha256Hex(raw));

        User intended = new User();
        intended.setEmail("partner@example.com");

        when(invitationRepository.findByTokenHash(PartnershipService.sha256Hex(raw))).thenReturn(Optional.of(inv));

        assertThrows(BusinessRuleException.class, () ->
                partnershipService.respondToInvitation(raw, intended, true));
        assertEquals(InvitationStatus.EXPIRED, inv.getStatus());
    }

    @Test
    void preventsRequesterFromApprovingOwnChangeRequest() {
        User requester = new User();
        ReflectionTestUtils.setField(requester, "id", 1L);
        requester.setEmail("owner@example.com");

        PartnershipChangeRequest req = new PartnershipChangeRequest();
        req.setRequestedBy(requester);
        req.setStatus(ChangeRequestStatus.PENDING);

        when(changeRequestRepository.findById(99L)).thenReturn(Optional.of(req));

        assertThrows(AccessDeniedException.class, () ->
                partnershipService.decideChangeRequest(99L, requester, true, "self approve"));
        assertEquals(ChangeRequestStatus.PENDING, req.getStatus());
    }

    @Test
    void marksStaleRequestSupersededWhenVersionChanged() {
        User requester = new User();
        ReflectionTestUtils.setField(requester, "id", 1L);
        User approver = new User();
        ReflectionTestUtils.setField(approver, "id", 2L);

        Partnership p = new Partnership();
        ReflectionTestUtils.setField(p, "version", 5L); // moved past original 3L
        p.setBusiness(new Business());

        PartnershipChangeRequest req = new PartnershipChangeRequest();
        ReflectionTestUtils.setField(req, "id", 10L);
        req.setRequestedBy(requester);
        req.setPartnership(p);
        req.setOriginalRecordVersion(3L);
        req.setStatus(ChangeRequestStatus.PENDING);

        Approval app = new Approval();
        app.setDecision(ApprovalDecision.PENDING);
        app.setApproverUser(approver);

        when(changeRequestRepository.findById(10L)).thenReturn(Optional.of(req));
        when(approvalRepository.findByChangeRequestIdAndApproverUserId(10L, 2L)).thenReturn(Optional.of(app));

        assertThrows(BusinessRuleException.class, () ->
                partnershipService.decideChangeRequest(10L, approver, true, "looks good"));
        assertEquals(ChangeRequestStatus.SUPERSEDED, req.getStatus());
    }
}
