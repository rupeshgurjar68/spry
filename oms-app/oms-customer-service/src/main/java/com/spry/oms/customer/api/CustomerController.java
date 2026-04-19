package com.spry.oms.customer.api;

import com.spry.oms.common.api.ApiResponse;
import com.spry.oms.common.api.OmsApiPaths;
import com.spry.oms.customer.service.CustomerService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequiredArgsConstructor
@RequestMapping(OmsApiPaths.CUSTOMERS)
public class CustomerController {
    private final CustomerService customerService;

    @PostMapping
    public ResponseEntity<ApiResponse<CustomerDtos.CustomerResponse>> create(@Valid @RequestBody CustomerDtos.CustomerRequest req) {
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.ok(customerService.create(req), "Customer created"));
    }

    @GetMapping
    public ResponseEntity<ApiResponse<List<CustomerDtos.CustomerResponse>>> getAll() {
        return ResponseEntity.ok(ApiResponse.ok(customerService.getAll(), "Customers fetched"));
    }

    @GetMapping("/{id}")
    public ResponseEntity<ApiResponse<CustomerDtos.CustomerResponse>> getById(@PathVariable Long id) {
        return ResponseEntity.ok(ApiResponse.ok(customerService.getById(id), "Customer fetched"));
    }
}
