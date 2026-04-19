package com.spry.oms.security.starter;

import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.context.annotation.ComponentScan;
import org.springframework.context.annotation.Import;

@AutoConfiguration
@ComponentScan(basePackageClasses = {JwtService.class, JwtAuthFilter.class})
@Import(ResourceServerSecurityConfig.class)
public class OmsSecurityAutoConfiguration {
}
