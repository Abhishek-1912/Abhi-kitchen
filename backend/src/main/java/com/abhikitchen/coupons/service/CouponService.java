package com.abhikitchen.coupons.service;

import com.abhikitchen.common.audit.service.AuditService;
import com.abhikitchen.common.error.ApiException;
import com.abhikitchen.common.web.Money;
import com.abhikitchen.coupons.domain.Coupon;
import com.abhikitchen.coupons.domain.CouponUsage;
import com.abhikitchen.coupons.domain.DiscountType;
import com.abhikitchen.coupons.repository.CouponRepository;
import com.abhikitchen.coupons.repository.CouponUsageRepository;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.util.List;
import java.util.Locale;
import java.util.UUID;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** All coupon conditions are decided here (PRD 16). One coupon per order, taken off the subtotal (D12). */
@Service
@Transactional
public class CouponService {

    private final CouponRepository coupons;
    private final CouponUsageRepository usages;
    private final AuditService audit;

    CouponService(CouponRepository coupons, CouponUsageRepository usages, AuditService audit) {
        this.coupons = coupons;
        this.usages = usages;
        this.audit = audit;
    }

    @Transactional(readOnly = true)
    public AppliedCoupon evaluate(UUID customerId, String code, BigDecimal subtotal) {
        return apply(coupons.findByCode(normalise(code)).orElseThrow(CouponService::unknown), customerId, subtotal);
    }

    /** Checks again while holding the coupon, then records the use. Call inside the order transaction. */
    public AppliedCoupon redeem(UUID customerId, String code, BigDecimal subtotal, UUID orderId) {
        AppliedCoupon applied =
                apply(coupons.lockByCode(normalise(code)).orElseThrow(CouponService::unknown), customerId, subtotal);
        CouponUsage usage = new CouponUsage();
        usage.setCouponId(applied.couponId());
        usage.setCustomerId(customerId);
        usage.setOrderId(orderId);
        usages.saveAndFlush(usage);
        return applied;
    }

    /** A cancelled or rejected order gives the use back. */
    public void release(UUID orderId) {
        usages.deleteByOrderId(orderId);
    }

    @Transactional(readOnly = true)
    public List<CouponViews.Offer> available(UUID customerId) {
        Instant now = Instant.now();
        return coupons.findAll(Sort.by("code")).stream()
                .filter(c -> running(c, now) && !usedUp(c, customerId))
                .map(c -> new CouponViews.Offer(c.getCode(), c.getDiscountType(), Money.format(c.getDiscountValue()),
                        Money.format(c.getMinOrderAmount()), Money.format(c.getMaxDiscount()), c.getExpiryDate()))
                .toList();
    }

    @Transactional(readOnly = true)
    public List<CouponViews.Admin> all() {
        return coupons.findAll(Sort.by(Sort.Direction.DESC, "createdAt")).stream().map(this::view).toList();
    }

    public CouponViews.Admin create(UUID adminId, CouponViews.Input input) {
        return save(adminId, new Coupon(), input, "CREATE_COUPON");
    }

    public CouponViews.Admin update(UUID adminId, UUID id, CouponViews.Input input) {
        return save(adminId, require(id), input, "UPDATE_COUPON");
    }

    public CouponViews.Admin setActive(UUID adminId, UUID id, boolean active) {
        Coupon coupon = require(id);
        coupon.setActive(active);
        audit.record(adminId, active ? "ACTIVATE_COUPON" : "DEACTIVATE_COUPON", "Coupon", id);
        return view(coupon);
    }

    private CouponViews.Admin save(UUID adminId, Coupon c, CouponViews.Input in, String action) {
        if (!in.expiryDate().isAfter(in.startDate())) {
            throw invalid("The expiry must be after the start");
        }
        if (in.discountType() == DiscountType.PERCENTAGE && in.discountValue().compareTo(BigDecimal.valueOf(100)) > 0) {
            throw invalid("A percentage cannot exceed 100");
        }
        c.setCode(normalise(in.code()));
        c.setDiscountType(in.discountType());
        c.setDiscountValue(in.discountValue());
        c.setMinOrderAmount(in.minOrderAmount() == null ? BigDecimal.ZERO : in.minOrderAmount());
        c.setMaxDiscount(in.maxDiscount());
        c.setStartDate(in.startDate());
        c.setExpiryDate(in.expiryDate());
        c.setMaxUsage(in.maxUsage());
        c.setPerCustomerLimit(in.perCustomerLimit());
        c.setActive(in.active());
        Coupon saved = coupons.saveAndFlush(c);
        audit.record(adminId, action, "Coupon", saved.getId());
        return view(saved);
    }

    private AppliedCoupon apply(Coupon c, UUID customerId, BigDecimal subtotal) {
        if (!running(c, Instant.now())) {
            throw refused("COUPON_NOT_ACTIVE", "This coupon is not valid right now");
        }
        if (usedUp(c, customerId)) {
            throw refused("COUPON_USED_UP", "This coupon has reached its limit");
        }
        if (subtotal.compareTo(c.getMinOrderAmount()) < 0) {
            throw refused("COUPON_MINIMUM_NOT_MET",
                    "Add items worth " + Money.format(c.getMinOrderAmount()) + " to use this coupon");
        }
        BigDecimal discount = c.getDiscountType() == DiscountType.FLAT ? c.getDiscountValue()
                : subtotal.multiply(c.getDiscountValue()).divide(BigDecimal.valueOf(100), 2, RoundingMode.HALF_UP);
        if (c.getMaxDiscount() != null) {
            discount = discount.min(c.getMaxDiscount());
        }
        return new AppliedCoupon(c.getId(), c.getCode(), discount.min(subtotal));
    }

    private static boolean running(Coupon c, Instant now) {
        return c.isActive() && !now.isBefore(c.getStartDate()) && now.isBefore(c.getExpiryDate());
    }

    private boolean usedUp(Coupon c, UUID customerId) {
        return (c.getMaxUsage() != null && usages.countByCouponId(c.getId()) >= c.getMaxUsage())
                || (c.getPerCustomerLimit() != null
                        && usages.countByCouponIdAndCustomerId(c.getId(), customerId) >= c.getPerCustomerLimit());
    }

    private CouponViews.Admin view(Coupon c) {
        return new CouponViews.Admin(c.getId(), c.getCode(), c.getDiscountType(), Money.format(c.getDiscountValue()),
                Money.format(c.getMinOrderAmount()), Money.format(c.getMaxDiscount()), c.getStartDate(),
                c.getExpiryDate(), c.getMaxUsage(), c.getPerCustomerLimit(), c.isActive(),
                usages.countByCouponId(c.getId()));
    }

    private Coupon require(UUID id) {
        return coupons.findById(id)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "COUPON_NOT_FOUND", "Coupon not found"));
    }

    private static String normalise(String code) {
        return code.trim().toUpperCase(Locale.ROOT);
    }

    private static ApiException unknown() {
        return refused("COUPON_UNKNOWN", "That coupon code does not exist");
    }

    private static ApiException refused(String code, String message) {
        return new ApiException(HttpStatus.CONFLICT, code, message);
    }

    private static ApiException invalid(String message) {
        return new ApiException(HttpStatus.BAD_REQUEST, "INVALID_COUPON", message);
    }
}
