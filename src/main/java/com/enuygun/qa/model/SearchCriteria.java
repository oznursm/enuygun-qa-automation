package com.enuygun.qa.model;

import java.time.LocalDate;
import java.util.Objects;

public record SearchCriteria(
        String origin,
        String destination,
        LocalDate departureDate,
        LocalDate returnDate,
        TripType tripType,
        String airline,
        TimeRange departureTimeRange
) {

    public SearchCriteria {
        Objects.requireNonNull(origin, "origin must not be null");
        Objects.requireNonNull(destination, "destination must not be null");
        Objects.requireNonNull(departureDate, "departureDate must not be null");
        Objects.requireNonNull(tripType, "tripType must not be null");

        if (tripType == TripType.ROUND_TRIP && returnDate == null) {
            throw new IllegalArgumentException("Round-trip search must include returnDate");
        }
    }

    public static SearchCriteria oneWay(String origin, String destination, LocalDate departureDate) {
        return new SearchCriteria(origin, destination, departureDate, null, TripType.ONE_WAY, null, null);
    }

    public static SearchCriteria roundTrip(String origin, String destination, LocalDate departureDate, LocalDate returnDate) {
        return new SearchCriteria(origin, destination, departureDate, returnDate, TripType.ROUND_TRIP, null, null);
    }

    public SearchCriteria withAirline(String airline) {
        return new SearchCriteria(origin, destination, departureDate, returnDate, tripType, airline, departureTimeRange);
    }

    public SearchCriteria withDepartureTimeRange(TimeRange departureTimeRange) {
        return new SearchCriteria(origin, destination, departureDate, returnDate, tripType, airline, departureTimeRange);
    }

    public boolean isRoundTrip() {
        return tripType == TripType.ROUND_TRIP;
    }
}

