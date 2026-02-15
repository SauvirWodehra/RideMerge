package com.sauvir.Airport.service;

import com.sauvir.Airport.config.MatchingProperties;
import java.time.Instant;
import java.time.ZoneOffset;
import java.time.ZonedDateTime;
import org.springframework.stereotype.Service;

@Service
public class MatchingKeyService {
    private final MatchingProperties properties;

    public MatchingKeyService(MatchingProperties properties) {
        this.properties = properties;
    }

    public String zoneFor(double lat, double lng) {
        double roundedLat = Math.round(lat * 100.0) / 100.0;
        double roundedLng = Math.round(lng * 100.0) / 100.0;
        return roundedLat + "," + roundedLng;
    }

    public Instant timeWindowStart(Instant pickupTime) {
        ZonedDateTime utc = pickupTime.atZone(ZoneOffset.UTC);
        int minutes = properties.timeWindowMinutes();
        int windowStartMinute = (utc.getMinute() / minutes) * minutes;
        return utc.withMinute(windowStartMinute).withSecond(0).withNano(0).toInstant();
    }

    public String bucketKey(String originZone, String destZone, Instant timeWindowStart) {
        return originZone + "|" + destZone + "|" + timeWindowStart.toString();
    }
}
