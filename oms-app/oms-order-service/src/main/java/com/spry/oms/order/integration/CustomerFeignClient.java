package com.spry.oms.order.integration;

import com.spry.oms.common.api.ApiResponse;
import com.spry.oms.common.api.OmsApiPaths;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

@FeignClient(name = "customer-service", contextId = "customerFeign", fallback = CustomerFeignClientFallback.class,
        configuration = FeignClientConfig.class)
public interface CustomerFeignClient {

    @GetMapping(OmsApiPaths.CUSTOMER_BY_ID)
    ApiResponse<CustomerSnapshot> getCustomer(@PathVariable("id") Long id);
}
