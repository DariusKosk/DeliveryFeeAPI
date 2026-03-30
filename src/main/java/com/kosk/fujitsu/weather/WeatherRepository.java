package com.kosk.fujitsu.weather;

import org.springframework.data.jpa.repository.JpaRepository;
import java.time.LocalDateTime;
import java.util.Optional;

public interface WeatherRepository extends JpaRepository<WeatherObservation, Long> {
    Optional<WeatherObservation> findTopByWmoCodeOrderByObservationTimestampDesc(String wmoCode);
    Optional<WeatherObservation> findTopByStationNameOrderByObservationTimestampDesc(String stationName);

    Optional<WeatherObservation> findTopByWmoCodeAndObservationTimestampLessThanEqualOrderByObservationTimestampDesc(String wmoCode, LocalDateTime observationTimestamp);
    Optional<WeatherObservation> findTopByStationNameAndObservationTimestampLessThanEqualOrderByObservationTimestampDesc(String stationName, LocalDateTime observationTimestamp);

    // Find the earliest observation at or after the given timestamp (useful when searching for the closest entry)
    Optional<WeatherObservation> findTopByWmoCodeAndObservationTimestampGreaterThanEqualOrderByObservationTimestampAsc(String wmoCode, LocalDateTime observationTimestamp);
    Optional<WeatherObservation> findTopByStationNameAndObservationTimestampGreaterThanEqualOrderByObservationTimestampAsc(String stationName, LocalDateTime observationTimestamp);
}
