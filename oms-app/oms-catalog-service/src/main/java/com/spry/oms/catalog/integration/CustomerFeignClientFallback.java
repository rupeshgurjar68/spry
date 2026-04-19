package com.spry.oms.catalog.integration;

import com.spry.oms.common.api.ApiResponse;
import com.spry.oms.common.exception.ServiceUnavailableException;
import org.springframework.stereotype.Component;

@Component
public class CustomerFeignClientFallback implements CustomerFeignClient {

    @Override
    public ApiResponse<CustomerSnapshot> getCustomer(Long id) {
        throw new ServiceUnavailableException("customer-service unavailable or circuit open");
    }
}
