package com.abhikitchen.coupons.service;

import com.abhikitchen.common.audit.service.AuditService;
import com.abhikitchen.common.error.ApiException;
import com.abhikitchen.coupons.domain.Banner;
import com.abhikitchen.coupons.repository.BannerRepository;
import java.util.List;
import java.util.UUID;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** The promotional pictures at the top of the home screen. */
@Service
@Transactional
public class BannerService {

    private static final Sort IN_ORDER = Sort.by("sortOrder", "title", "id");

    private final BannerRepository banners;
    private final AuditService audit;

    BannerService(BannerRepository banners, AuditService audit) {
        this.banners = banners;
        this.audit = audit;
    }

    @Transactional(readOnly = true)
    public List<BannerViews.Banner> showing() {
        return all().stream().filter(BannerViews.Banner::active).toList();
    }

    @Transactional(readOnly = true)
    public List<BannerViews.Banner> all() {
        return banners.findAll(IN_ORDER).stream().map(BannerService::view).toList();
    }

    public BannerViews.Banner create(UUID adminId, BannerViews.Input input) {
        return save(adminId, new Banner(), input, "CREATE_BANNER");
    }

    public BannerViews.Banner update(UUID adminId, UUID id, BannerViews.Input input) {
        return save(adminId, require(id), input, "UPDATE_BANNER");
    }

    public void delete(UUID adminId, UUID id) {
        banners.delete(require(id));
        audit.record(adminId, "DELETE_BANNER", "Banner", id);
    }

    private BannerViews.Banner save(UUID adminId, Banner banner, BannerViews.Input in, String action) {
        banner.setTitle(in.title().trim());
        banner.setImageUrl(in.imageUrl());
        banner.setActive(in.active() == null || in.active());
        banner.setSortOrder(in.sortOrder() == null ? 0 : in.sortOrder());
        Banner saved = banners.saveAndFlush(banner);
        audit.record(adminId, action, "Banner", saved.getId());
        return view(saved);
    }

    private Banner require(UUID id) {
        return banners.findById(id)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "BANNER_NOT_FOUND", "Banner not found"));
    }

    private static BannerViews.Banner view(Banner b) {
        return new BannerViews.Banner(b.getId(), b.getTitle(), b.getImageUrl(), b.isActive(), b.getSortOrder());
    }
}
