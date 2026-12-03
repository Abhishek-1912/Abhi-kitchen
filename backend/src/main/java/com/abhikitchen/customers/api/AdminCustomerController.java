package com.abhikitchen.customers.api;

import com.abhikitchen.common.error.ApiException;
import com.abhikitchen.common.web.PageResponse;
import com.abhikitchen.customers.service.CustomerDirectory;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/admin/customers")
class AdminCustomerController {

    private final CustomerDirectory customers;

    AdminCustomerController(CustomerDirectory customers) {
        this.customers = customers;
    }

    @GetMapping
    PageResponse<CustomerDirectory.Customer> search(@RequestParam(required = false) String q,
            @RequestParam(defaultValue = "0") int page, @RequestParam(defaultValue = "20") int size) {
        if (q != null && q.length() > 100) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "INVALID_SEARCH", "Type up to 100 characters to search");
        }
        return customers.search(q, page, size);
    }

    @GetMapping("/{id}")
    CustomerDirectory.WithOrders get(@PathVariable UUID id, @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return customers.get(id, page, size);
    }
}
