package com.kosk.fujitsu.weather;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import com.kosk.fujitsu.config.WeatherProperties;
import org.springframework.http.ResponseEntity;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.client.RestTemplate;
import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.w3c.dom.NodeList;

import javax.xml.parsers.DocumentBuilder;
import javax.xml.parsers.DocumentBuilderFactory;
import java.io.ByteArrayInputStream;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.Optional;
import java.util.Set;
import java.time.Duration;


/**
 * Imports the Estonian Environment Agency XML feed on a schedule and stores observations for the configured stations.
 */
@Service
public class WeatherService {

    private final WeatherRepository repository;
    private final Logger log = LoggerFactory.getLogger(WeatherService.class);
    private final RestTemplate restTemplate = new RestTemplate();

    private final WeatherProperties properties;

    private static final Set<String> TARGET_STATIONS = Set.of("Tallinn-Harku", "Tartu-Tõravere", "Pärnu");

    public WeatherService(WeatherRepository repository, WeatherProperties properties) {
        this.repository = repository;
        this.properties = properties;
    }

    public Optional<WeatherObservation> getLatestByWmo(String wmoCode) {
        return repository.findTopByWmoCodeOrderByObservationTimestampDesc(wmoCode);
    }

    public Optional<WeatherObservation> getLatestByStation(String stationName) {
        return repository.findTopByStationNameOrderByObservationTimestampDesc(stationName);
    }

    public Optional<WeatherObservation> getLatestByStationAt(String stationName, LocalDateTime timestamp) {
        return repository.findTopByStationNameAndObservationTimestampLessThanEqualOrderByObservationTimestampDesc(stationName, timestamp);
    }

    /**
     * Find the observation closest to the given timestamp. If there are observations
     * both before and after the timestamp, the one with the smaller absolute time
     * difference is returned. If equal, the earlier observation is chosen.
     */
    public Optional<WeatherObservation> getClosestByStationAt(String stationName, LocalDateTime timestamp) {
        Optional<WeatherObservation> before = repository.findTopByStationNameAndObservationTimestampLessThanEqualOrderByObservationTimestampDesc(stationName, timestamp);
        Optional<WeatherObservation> after = repository.findTopByStationNameAndObservationTimestampGreaterThanEqualOrderByObservationTimestampAsc(stationName, timestamp);

        if (before.isEmpty()) return after;
        if (after.isEmpty()) return before;

        long diffBefore = Math.abs(Duration.between(before.get().getObservationTimestamp(), timestamp).toMillis());
        long diffAfter = Math.abs(Duration.between(after.get().getObservationTimestamp(), timestamp).toMillis());
        return diffBefore <= diffAfter ? before : after;
    }

    public WeatherObservation save(WeatherObservation obs) {
        return repository.save(obs);
    }

    @Scheduled(cron = "${weather.import.cron:0 15 * * * *}")
    @Transactional
    public void importWeather() {
        log.info("Running scheduled weather import from {}", properties.getUrl());

        Optional<String> xmlOpt = fetchObservationsXml();
        if (xmlOpt.isEmpty()) {
            log.warn("No XML fetched from {}", properties.getUrl());
            return;
        }

        Document doc = parseXml(xmlOpt.get());
        if (doc == null) {
            log.warn("Failed to parse observations XML");
            return;
        }

        processDocument(doc);
    }

    private Optional<String> fetchObservationsXml() {
        try {
            ResponseEntity<String> resp = restTemplate.getForEntity(properties.getUrl(), String.class);
            if (!resp.getStatusCode().is2xxSuccessful() || resp.getBody() == null) {
                log.warn("Failed to fetch observations: status={}, url={}", resp.getStatusCode(), properties.getUrl());
                return Optional.empty();
            }
            return Optional.of(resp.getBody());
        } catch (Exception e) {
            log.error("Error fetching observations from {}", properties.getUrl(), e);
            return Optional.empty();
        }
    }

    private Document parseXml(String xml) {
        try {
            DocumentBuilderFactory dbf = DocumentBuilderFactory.newInstance();
            DocumentBuilder db = dbf.newDocumentBuilder();
            Document doc = db.parse(new ByteArrayInputStream(xml.getBytes(StandardCharsets.UTF_8)));
            doc.getDocumentElement().normalize();
            return doc;
        } catch (Exception e) {
            log.error("Error parsing XML", e);
            return null;
        }
    }

    private void processDocument(Document doc) {
        String tsAttr = doc.getDocumentElement().getAttribute("timestamp");
        long epoch = parseEpochOrNow(tsAttr);
        LocalDateTime obsTime = LocalDateTime.ofInstant(Instant.ofEpochSecond(epoch), ZoneId.systemDefault());

        NodeList stations = doc.getElementsByTagName("station");
        for (int i = 0; i < stations.getLength(); i++) {
            Element stationEl = (Element) stations.item(i);
            String name = getChildText(stationEl, "name");
            if (name == null) continue;
            if (!TARGET_STATIONS.contains(name.trim())) continue;
            processStation(stationEl, obsTime);
        }
    }

    private void processStation(Element stationEl, LocalDateTime obsTime) {
        String name = getChildText(stationEl, "name");
        String wmocode = getChildText(stationEl, "wmocode");
        String airTempStr = getChildText(stationEl, "airtemperature");
        String windStr = getChildText(stationEl, "windspeed");
        String phen = getChildText(stationEl, "phenomenon");

        Double airTemp = parseDoubleOrNull(airTempStr);
        Double wind = parseDoubleOrNull(windStr);
        WeatherObservation obs = new WeatherObservation(
            name,
            (wmocode == null || wmocode.isBlank()) ? null : wmocode,
            airTemp,
            wind,
            phen,
            obsTime
        );

        repository.save(obs);
        log.info("Imported observation for {} (wmo={}) at {}", name, obs.getWmoCode(), obs.getObservationTimestamp());
    }

    private long parseEpochOrNow(String tsAttr) {
        try {
            // Use the timestamp attribute from the root if present; otherwise, use now.
            return (tsAttr == null || tsAttr.isBlank()) ? Instant.now().getEpochSecond() : Long.parseLong(tsAttr);
        } catch (Exception e) {
            return Instant.now().getEpochSecond();
        }
    }

    private String getChildText(Element parent, String tagName) {
        NodeList nodes = parent.getElementsByTagName(tagName);
        if (nodes.getLength() == 0) return null;
        String text = nodes.item(0).getTextContent();
        return text == null ? null : text.trim();
    }

    private Double parseDoubleOrNull(String s) {
        if (s == null || s.isBlank()) return null;
        try {
            return Double.parseDouble(s.trim());
        } catch (NumberFormatException ex) {
            return null;
        }
    }

}
