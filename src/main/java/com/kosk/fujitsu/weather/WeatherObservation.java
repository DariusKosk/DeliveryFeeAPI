package com.kosk.fujitsu.weather;

import jakarta.persistence.*;
import java.time.LocalDateTime;

/**
 * JPA entity representing a single weather observation.
 */
@Entity
@Table(name = "weather_observation") 
public class WeatherObservation {

    @Id // primary key
    @GeneratedValue(strategy = GenerationType.IDENTITY) // database-generated identity
    private Long id;

    @Column(name = "station_name")
    private String stationName;

    @Column(name = "wmo_code")
    private String wmoCode;

    @Column(name = "air_temperature")
    private Double airTemperature;

    @Column(name = "wind_speed")
    private Double windSpeed;

    @Column(name = "weather_phenomenon")
    private String weatherPhenomenon;

    @Column(name = "observation_timestamp")
    private LocalDateTime observationTimestamp;

    // Default constructor
    public WeatherObservation() {}

    // Constructor for creating observations
    public WeatherObservation(String stationName, String wmoCode, Double airTemperature, Double windSpeed, String weatherPhenomenon, LocalDateTime observationTimestamp) {
        this.stationName = stationName;
        this.wmoCode = wmoCode;
        this.airTemperature = airTemperature;
        this.windSpeed = windSpeed;
        this.weatherPhenomenon = weatherPhenomenon;
        this.observationTimestamp = observationTimestamp;
    }

    // Getters / setters
    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getStationName() { return stationName; }
    public void setStationName(String stationName) { this.stationName = stationName; }

    public String getWmoCode() { return wmoCode; }
    public void setWmoCode(String wmoCode) { this.wmoCode = wmoCode; }

    public Double getAirTemperature() { return airTemperature; }
    public void setAirTemperature(Double airTemperature) { this.airTemperature = airTemperature; }

    public Double getWindSpeed() { return windSpeed; }
    public void setWindSpeed(Double windSpeed) { this.windSpeed = windSpeed; }

    public String getWeatherPhenomenon() { return weatherPhenomenon; }
    public void setWeatherPhenomenon(String weatherPhenomenon) { this.weatherPhenomenon = weatherPhenomenon; }

    public LocalDateTime getObservationTimestamp() { return observationTimestamp; }
    public void setObservationTimestamp(LocalDateTime observationTimestamp) { this.observationTimestamp = observationTimestamp; }

    @Override
    public String toString() {
        return "WeatherObservation{" +
                "id=" + id +
                ", stationName='" + stationName + '\'' +
                ", wmoCode='" + wmoCode + '\'' +
                ", airTemperature=" + airTemperature +
                ", windSpeed=" + windSpeed +
                ", weatherPhenomenon='" + weatherPhenomenon + '\'' +
                ", observationTimestamp=" + observationTimestamp +
                '}';
    }

}
