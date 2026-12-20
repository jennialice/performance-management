package org.performancemanagement.infrastructure.configuration;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.time.Clock;
import java.time.ZoneId;

@Configuration
public class ClockConfiguration {
    @Bean
    public Clock businessClock(@Value("${journal.time-zone}") String zone) {
        return Clock.system(ZoneId.of(zone));
    }
}
