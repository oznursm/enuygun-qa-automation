package com.enuygun.qa.model;

import java.math.BigDecimal;

public record AirlinePriceStats(
        String airline,
        BigDecimal minPrice,
        BigDecimal maxPrice,
        BigDecimal averagePrice,
        int flightCount
) {
}
