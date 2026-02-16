package com.airportlookup.observability;

import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.Timer;
import org.springframework.stereotype.Component;

/**
 * Custom application metrics for airport lookups.
 */
@Component
public class LookupMetrics {

    private final MeterRegistry registry;

    public LookupMetrics(MeterRegistry registry) {
        this.registry = registry;
    }

    public void recordRequest(String outcome) {
        Counter.builder("airport_lookup_requests_total")
                .tag("outcome", outcome)
                .description("Total airport lookup requests")
                .register(registry)
                .increment();
    }

    public Timer.Sample startUpstreamTimer() {
        return Timer.start(registry);
    }

    public void stopUpstreamTimer(Timer.Sample sample, String status) {
        sample.stop(Timer.builder("airport_lookup_upstream_latency")
                .tag("status", status)
                .description("Upstream call latency")
                .register(registry));
    }
}
