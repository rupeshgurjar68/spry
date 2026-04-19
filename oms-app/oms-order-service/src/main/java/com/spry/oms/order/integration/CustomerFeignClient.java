package com.spry.oms.order.integration;

import com.spry.oms.common.api.ApiResponse;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

@FeignClient(name = "customer-service", contextId = "customerFeign", fallback = CustomerFeignClientFallback.class,
        configuration = FeignClientConfig.class)
public interface CustomerFeignClient {

    @GetMapping("/api/v1/customers/{id}")
    ApiResponse<CustomerSnapshot> getCustomer(@PathVariable("id") Long id);
}
