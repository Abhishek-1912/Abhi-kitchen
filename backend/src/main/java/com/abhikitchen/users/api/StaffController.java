package com.abhikitchen.users.api;

import com.abhikitchen.users.service.StaffService;
import com.abhikitchen.users.service.UserAccount;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/admin/staff")
class StaffController {

    record NewStaff(@NotBlank @Size(max = 120) String name, @NotBlank @Size(max = 20) String phone,
            @NotBlank @Size(max = 254) String email, @NotBlank @Size(min = 12, max = 72) String password,
            Boolean canAcceptRejectOrders) {
    }

    record Change(@NotNull Boolean active, @NotNull Boolean canAcceptRejectOrders) {
    }

    record Member(UUID id, String name, String phone, String email, boolean active, boolean canAcceptRejectOrders) {
    }

    private final StaffService staff;

    StaffController(StaffService staff) {
        this.staff = staff;
    }

    @GetMapping
    List<Member> all() {
        return staff.all().stream().map(StaffController::view).toList();
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    Member create(@AuthenticationPrincipal UUID adminId, @Valid @RequestBody NewStaff request) {
        return view(staff.create(adminId, request.name(), request.phone(), request.email(), request.password(),
                Boolean.TRUE.equals(request.canAcceptRejectOrders())));
    }

    @PutMapping("/{id}")
    Member update(@AuthenticationPrincipal UUID adminId, @PathVariable UUID id, @Valid @RequestBody Change change) {
        return view(staff.update(adminId, id, change.active(), change.canAcceptRejectOrders()));
    }

    private static Member view(UserAccount a) {
        return new Member(a.id(), a.name(), a.phone(), a.email(), a.active(), a.canAcceptRejectOrders());
    }
}
