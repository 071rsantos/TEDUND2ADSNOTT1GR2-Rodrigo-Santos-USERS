package br.com.projeto.userservice.config;

import java.time.Clock;
import java.time.ZoneId;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration(proxyBeanMethods = false)
public class ClockConfiguration {
    @Bean
    Clock applicationClock() {
        return Clock.system(ZoneId.of("America/Bahia"));
    }
}
