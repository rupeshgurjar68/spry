package com.spry.oms.customer.service;

import com.spry.oms.common.exception.NotFoundException;
import com.spry.oms.customer.api.CustomerDtos;
import com.spry.oms.customer.domain.Customer;
import com.spry.oms.customer.repository.CustomerRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
@RequiredArgsConstructor
public class CustomerService {
    private final CustomerRepository customerRepository;

    public CustomerDtos.CustomerResponse create(CustomerDtos.CustomerRequest request) {
        Customer customer = new Customer();
        customer.setName(request.name());
        customer.setEmail(request.email());
        customer.setAddress(request.address());
        return toResponse(customerRepository.save(customer));
    }

    public List<CustomerDtos.CustomerResponse> getAll() {
        return customerRepository.findAll().stream().map(this::toResponse).toList();
    }

    public CustomerDtos.CustomerResponse getById(Long id) {
        return toResponse(customerRepository.findById(id).orElseThrow(() -> new NotFoundException("Customer not found")));
    }

    private CustomerDtos.CustomerResponse toResponse(Customer c) {
        return new CustomerDtos.CustomerResponse(c.getId(), c.getName(), c.getEmail(), c.getAddress());
    }
}
