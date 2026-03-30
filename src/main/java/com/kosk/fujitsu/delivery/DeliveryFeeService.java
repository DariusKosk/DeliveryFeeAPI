package com.kosk.fujitsu.delivery;

import com.kosk.fujitsu.exceptions.ForbiddenVehicleException;
import com.kosk.fujitsu.exceptions.UnsupportedCityException;
import com.kosk.fujitsu.exceptions.UnsupportedVehicleTypeException;
import com.kosk.fujitsu.weather.WeatherObservation;
import com.kosk.fujitsu.weather.WeatherService;

import org.springframework.stereotype.Service;

import java.text.Normalizer;
import java.time.LocalDateTime;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;

/**
 * Delivery pricing logic 
 *
 * What this class does
 * - Looks up the regional base fee for the requested city and vehicle type.
 * - Fetches the latest (or historical) weather for the city's station and applies
 *   small, focused surcharges when conditions require them.
 * - Raises a clear {@link ForbiddenVehicleException} when a vehicle should not be used
 *   because of dangerous weather.
 *
 */
@Service
public class DeliveryFeeService {

    private final WeatherService weatherService;

        // Base fees mapping: city -> (vehicle -> fee in EUR).
        // Keys are normalized (lowercase, no accents), e.g. 'parnu'.
        private static final Map<String, Map<String, Double>> BASE_FEES = Map.of(
            "tallinn", Map.of("car", 4.0, "scooter", 3.5, "bike", 3.0),
            "tartu", Map.of("car", 3.5, "scooter", 3.0, "bike", 2.5),
            "parnu", Map.of("car", 3.0, "scooter", 2.5, "bike", 2.0)
        );

        // Which observation station corresponds to which city in our domain.
        // We store station names exactly as they appear in the XML/db so lookups are straightforward.
        private static final Map<String, String> CITY_TO_STATION = Map.of(
            "tallinn", "Tallinn-Harku",
            "tartu", "Tartu-Tõravere",
            "parnu", "Pärnu"
        );

    public DeliveryFeeService(WeatherService weatherService) {
        this.weatherService = weatherService;
    }

    /**
     * Calculate the delivery fee and return a clear breakdown.
     *
     * Friendly summary: give me a city and a vehicle type, optionally a datetime, and this
     * method returns the base fee plus any weather-based surcharges (ATEF, WSEF, WPEF).
     *
     * @param city user-provided city (Tallinn/Tartu/Pärnu), case-insensitive
     * @param vehicleType vehicle type (Car/Scooter/Bike), case-insensitive
     * @param at optional timestamp — if provided, the observation closest to this time is used (before or after)
     * @return detailed fee response with base fee, each surcharge and total
     */
    public DeliveryFeeResponse calculateFee(String city, String vehicleType, LocalDateTime at) {
        String cityKey = normalizeCity(city);
        String vtKey = normalizeVehicleType(vehicleType);

        Map<String, Double> feesForCity = BASE_FEES.get(cityKey);
        if (feesForCity == null) {
            throw new UnsupportedCityException(city);
        }

        Double baseFeeObj = feesForCity.get(vtKey);
        if (baseFeeObj == null) {
            throw new UnsupportedVehicleTypeException(vehicleType);
        }

        double baseFee = baseFeeObj;

        String stationName = CITY_TO_STATION.get(cityKey);
        Optional<WeatherObservation> obsOpt;
        if (at == null) {
            obsOpt = weatherService.getLatestByStation(stationName);
        } else {
            obsOpt = weatherService.getClosestByStationAt(stationName, at);
        }

        double atef = 0.0;
        double wsef = 0.0;
        double wpef = 0.0;

        String message;
        if (obsOpt.isEmpty()) {
            message = "No weather data available for " + stationName + "; returning base fee only.";
        } else {
            WeatherObservation obs = obsOpt.get();
            atef = computeAtef(vtKey, obs);
            wsef = computeWsef(vtKey, obs);
            wpef = computeWpef(vtKey, obs);
            message = "Calculated using weather observation from " + stationName + " at " + obs.getObservationTimestamp();
        }

        // Round final fee to two decimals (cents) for presentation as a monetary value.
        double total = Math.round((baseFee + atef + wsef + wpef) * 100.0) / 100.0;

        return new DeliveryFeeResponse(baseFee, atef, wsef, wpef, total, "EUR", message);
    }

    // Helper methods for business rules

    private double computeAtef(String vehicleType, WeatherObservation obs) {
        // Only scooters and bikes pay ATEF. If temperature data is missing, assume 0.
        if (obs == null || obs.getAirTemperature() == null) return 0.0;
        if (!vehicleType.equals("scooter") && !vehicleType.equals("bike")) return 0.0;

        double temp = obs.getAirTemperature();
        if (temp < -10.0) return 1.0;            // very cold
        if (temp >= -10.0 && temp < 0.0) return 0.5; // chilly
        return 0.0;                              // no surcharge
    }

    private double computeWsef(String vehicleType, WeatherObservation obs) {
        if (obs == null || obs.getWindSpeed() == null) return 0.0;
        if (!vehicleType.equals("bike")) return 0.0;

        double wind = obs.getWindSpeed();
        if (wind > 20.0) {
            // Riding is unsafe: clearly signal that.
            throw new ForbiddenVehicleException("Usage of selected vehicle type is forbidden due to wind speed: " + wind + " m/s");
        }
        if (wind >= 10.0) return 0.5; // windy
        return 0.0;                 // calm enough
    }

    private double computeWpef(String vehicleType, WeatherObservation obs) {
        // Only scooters and bikes pay WPEF. If missing, no surcharge.
        if (obs == null || obs.getWeatherPhenomenon() == null) return 0.0;
        if (!vehicleType.equals("scooter") && !vehicleType.equals("bike")) return 0.0;

        String phen = obs.getWeatherPhenomenon().toLowerCase(Locale.ROOT);

        // Glaze, hail, thunder — using the vehicle is forbidden.
        if (containsAny(phen, "glaze", "jäide", "hail", "rahe", "thunder", "äike")) {
            throw new ForbiddenVehicleException("Usage of selected vehicle type is forbidden due to weather phenomenon: " + obs.getWeatherPhenomenon());
        }

        // Snow / sleet -> higher surcharge
        if (containsAny(phen, "snow", "snowfall", "sleet", "lörts", "lum", "lumesadu")) {
            return 1.0; // slippery
        }

        // Rain -> smaller surcharge
        if (containsAny(phen, "rain", "vihm", "shower")) {
            return 0.5; // wet roads
        }

        return 0.0; // none of the listed conditions apply
    }

    private boolean containsAny(String text, String... keywords) {
        for (String k : keywords) if (text.contains(k)) return true;
        return false;
    }

    private String normalizeCity(String city) {
        if (city == null) throw new IllegalArgumentException("City must be provided");
        String s = city.trim().toLowerCase(Locale.ROOT);
        // e.g makes 'Pärnu' -> 'parnu'
        s = Normalizer.normalize(s, Normalizer.Form.NFD).replaceAll("\\p{M}", "");
        return s;
    }

    private String normalizeVehicleType(String vehicleType) {
        if (vehicleType == null) throw new IllegalArgumentException("Vehicle type must be provided");
        return vehicleType.trim().toLowerCase(Locale.ROOT);
    }

}
