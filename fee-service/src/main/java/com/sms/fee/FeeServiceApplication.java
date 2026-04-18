package com.sms.fee;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cloud.client.discovery.EnableDiscoveryClient;
import org.springframework.cloud.openfeign.EnableFeignClients;
import org.springframework.context.annotation.ComponentScan;
import org.springframework.data.jpa.repository.config.EnableJpaAuditing;
import org.springframework.scheduling.annotation.EnableScheduling;

/**
 * Fee Service — Entry Point
 *
 * Key annotations:
 *  @EnableFeignClients    — activates OpenFeign declarative HTTP client
 *  @EnableDiscoveryClient — registers with Eureka; Feign uses this for lb://student-service
 *  @EnableJpaAuditing     — auto-fills @CreatedDate / @LastModifiedDate
 *  @EnableScheduling      — activates FeeScheduler (nightly overdue marking)
 */
@SpringBootApplication
@EnableDiscoveryClient
@EnableFeignClients(basePackages = "com.sms.fee.client")
@EnableJpaAuditing
@EnableScheduling
@ComponentScan(basePackages = {"com.sms.fee"})
public class FeeServiceApplication {
    public static void main(String[] args) {
        SpringApplication.run(FeeServiceApplication.class, args);
    }
}
