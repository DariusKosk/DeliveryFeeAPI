package com.kosk.fujitsu.config;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

/**
 * Binds weather.import.* properties (e.g. weather.import.url, weather.import.cron).
 */
@Component
@ConfigurationProperties(prefix = "weather.import")
public class WeatherProperties {

    /**
     * Observations feed URL (weather.import.url)
     */
    private String url;

    /**
     * Cron expression for scheduler (weather.import.cron)
     */
    private String cron;

    public String getUrl() {
        return url;
    }

    public void setUrl(String url) {
        this.url = url;
    }

    public String getCron() {
        return cron;
    }

    public void setCron(String cron) {
        this.cron = cron;
    }
}
