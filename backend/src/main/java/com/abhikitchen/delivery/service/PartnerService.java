package com.abhikitchen.delivery.service;

import com.abhikitchen.common.audit.service.AuditService;
import com.abhikitchen.common.contact.Contacts;
import com.abhikitchen.common.error.ApiException;
import com.abhikitchen.common.web.PageResponse;
import com.abhikitchen.delivery.domain.ApprovalStatus;
import com.abhikitchen.delivery.domain.Availability;
import com.abhikitchen.delivery.domain.DeliveryPartner;
import com.abhikitchen.delivery.repository.DeliveryAssignmentRepository;
import com.abhikitchen.delivery.repository.DeliveryPartnerRepository;
import com.abhikitchen.users.service.UserAccount;
import com.abhikitchen.users.service.UserAccounts;
import java.util.UUID;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Own delivery partners: created, approved and deactivated by the admin (PRD 8.6). */
@Service
@Transactional
public class PartnerService {

    private static final Sort NEWEST = Sort.by(Sort.Direction.DESC, "createdAt");

    private final DeliveryPartnerRepository partners;
    private final DeliveryAssignmentRepository assignments;
    private final UserAccounts accounts;
    private final AuditService audit;

    PartnerService(DeliveryPartnerRepository partners, DeliveryAssignmentRepository assignments,
            UserAccounts accounts, AuditService audit) {
        this.partners = partners;
        this.assignments = assignments;
        this.accounts = accounts;
        this.audit = audit;
    }

    public DeliveryViews.Partner create(UUID adminId, DeliveryViews.NewPartner input) {
        String email = input.email() == null || input.email().isBlank() ? null : Contacts.email(input.email());
        UserAccount account =
                accounts.createDeliveryPartner(input.name().trim(), Contacts.mobile(input.phone()), email);
        DeliveryPartner partner = new DeliveryPartner();
        partner.setUserId(account.id());
        partner.setVehicleType(input.vehicleType().trim());
        partner.setVehicleNumber(input.vehicleNumber());
        partners.saveAndFlush(partner);
        audit.record(adminId, "CREATE_PARTNER", "DeliveryPartner", partner.getId());
        return view(partner);
    }

    @Transactional(readOnly = true)
    public PageResponse<DeliveryViews.Partner> all(int page, int size) {
        return PageResponse.of(partners.findAll(PageResponse.request(page, size, NEWEST)),
                list -> list.stream().map(this::view).toList());
    }

    public DeliveryViews.Partner decide(UUID adminId, UUID partnerId, boolean approved) {
        DeliveryPartner partner = lock(partnerId);
        if (!approved) {
            requireIdle(partnerId);
            partner.setAvailabilityStatus(Availability.OFFLINE);
        }
        partner.setApprovalStatus(approved ? ApprovalStatus.APPROVED : ApprovalStatus.DECLINED);
        audit.record(adminId, approved ? "APPROVE_PARTNER" : "DECLINE_PARTNER", "DeliveryPartner", partnerId);
        return view(partner);
    }

    public DeliveryViews.Partner setActive(UUID adminId, UUID partnerId, boolean active) {
        DeliveryPartner partner = lock(partnerId);
        if (!active) {
            requireIdle(partnerId);
            partner.setAvailabilityStatus(Availability.OFFLINE);
        }
        partner.setActive(active);
        audit.record(adminId, active ? "ACTIVATE_PARTNER" : "DEACTIVATE_PARTNER", "DeliveryPartner", partnerId);
        return view(partner);
    }

    @Transactional(readOnly = true)
    public DeliveryViews.Partner profile(UUID userId) {
        return view(of(userId));
    }

    public DeliveryViews.Partner setAvailability(UUID userId, boolean online) {
        DeliveryPartner partner = lock(working(userId).getId());
        if (!online && assignments.existsByPartnerIdAndStatusIn(partner.getId(), AssignmentSets.UNDER_WAY)) {
            throw new ApiException(HttpStatus.CONFLICT, "DELIVERY_IN_PROGRESS",
                    "Finish your current delivery before going offline");
        }
        partner.setAvailabilityStatus(online ? Availability.ONLINE : Availability.OFFLINE);
        return view(partner);
    }

    DeliveryPartner of(UUID userId) {
        return partners.findByUserId(userId).orElseThrow(PartnerService::notFound);
    }

    /** A partner who may take part in deliveries: approved and active. */
    DeliveryPartner working(UUID userId) {
        DeliveryPartner partner = of(userId);
        if (partner.getApprovalStatus() != ApprovalStatus.APPROVED || !partner.isActive()) {
            throw new ApiException(HttpStatus.FORBIDDEN, "PARTNER_NOT_APPROVED",
                    "Your delivery account is not active. Please contact the kitchen");
        }
        return partner;
    }

    UUID userIdOf(UUID partnerId) {
        return partners.findById(partnerId).orElseThrow(PartnerService::notFound).getUserId();
    }

    DeliveryPartner lock(UUID partnerId) {
        return partners.lockById(partnerId).orElseThrow(PartnerService::notFound);
    }

    DeliveryViews.Partner view(DeliveryPartner p) {
        UserAccount account = accounts.findById(p.getUserId()).orElse(null);
        return new DeliveryViews.Partner(p.getId(), account == null ? null : account.name(),
                account == null ? null : account.phone(), account == null ? null : account.email(),
                p.getVehicleType(), p.getVehicleNumber(), p.getApprovalStatus().name(), p.isActive(),
                p.getAvailabilityStatus().name(),
                assignments.existsByPartnerIdAndStatusIn(p.getId(), AssignmentSets.UNDER_WAY));
    }

    private void requireIdle(UUID partnerId) {
        if (assignments.existsByPartnerIdAndStatusIn(partnerId, AssignmentSets.OPEN)) {
            throw new ApiException(HttpStatus.CONFLICT, "PARTNER_HAS_DELIVERY",
                    "Cancel or finish this partner's delivery first");
        }
    }

    private static ApiException notFound() {
        return new ApiException(HttpStatus.NOT_FOUND, "PARTNER_NOT_FOUND", "Delivery partner not found");
    }
}
