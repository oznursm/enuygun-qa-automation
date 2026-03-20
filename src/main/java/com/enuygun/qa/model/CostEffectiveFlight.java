package com.enuygun.qa.model;

import java.math.BigDecimal;

public record CostEffectiveFlight(
        FlightCard flight,
        BigDecimal score,
        int durationMinutes,
        boolean directFlight
) {
}
