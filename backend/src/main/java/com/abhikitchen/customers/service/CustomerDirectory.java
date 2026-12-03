package com.abhikitchen.customers.service;

import com.abhikitchen.common.error.ApiException;
import com.abhikitchen.common.web.PageResponse;
import com.abhikitchen.orders.service.CustomerOrderService;
import com.abhikitchen.orders.service.OrderViews;
import com.abhikitchen.users.Role;
import com.abhikitchen.users.service.UserAccount;
import com.abhikitchen.users.service.UserAccounts;
import java.util.UUID;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** The admin's view of customers (PRD 8.6). Read only. */
@Service
@Transactional(readOnly = true)
public class CustomerDirectory {

    public record Customer(UUID id, String name, String phone, boolean phoneVerified, String email,
            boolean emailVerified, boolean active) {
    }

    public record WithOrders(Customer customer, PageResponse<OrderViews.Summary> orders) {
    }

    private final UserAccounts accounts;
    private final CustomerOrderService orders;

    CustomerDirectory(UserAccounts accounts, CustomerOrderService orders) {
        this.accounts = accounts;
        this.orders = orders;
    }

    public PageResponse<Customer> search(String query, int page, int size) {
        return PageResponse.of(accounts.customers(query, PageResponse.request(page, size, Sort.by("name", "id"))),
                list -> list.stream().map(CustomerDirectory::view).toList());
    }

    public WithOrders get(UUID id, int page, int size) {
        UserAccount account = accounts.findById(id)
                .filter(a -> a.role() == Role.CUSTOMER)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "CUSTOMER_NOT_FOUND",
                        "Customer not found"));
        return new WithOrders(view(account), orders.list(id, null, page, size));
    }

    private static Customer view(UserAccount a) {
        return new Customer(a.id(), a.name(), a.phone(), a.phoneVerified(), a.email(), a.emailVerified(), a.active());
    }
}
