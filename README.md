# Fujitsu Delivery Fee Service

Spring Boot service that calculates delivery fees for couriers using regional base fees and weather-based surcharges imported from the Estonian Environment Agency.

**Technologies**
- Java 17
- Spring Boot (Web, Data JPA, Scheduling)
- H2 (file-based during runtime; in-memory for tests)
- OpenAPI UI via `springdoc-openapi-starter-webmvc-ui` (if present in `pom.xml`)

**What this project provides**
- A scheduled importer (configurable cron) that fetches XML observations and persists historical weather rows for three stations: `Tallinn-Harku`, `Tartu-Tõravere`, `Pärnu`.
- A single REST endpoint to request delivery fee breakdown: `GET /api/delivery-fee`.
- Unit tests for the delivery fee calculation and controller-level MockMvc tests.

## Quick start
Requirements: Java 17, internet access to fetch the XML feed (for scheduled import).

Build and run (Linux/macOS):

```bash
./mvnw package
java -jar target/fujitsu-0.0.1-SNAPSHOT.jar
```

On Windows (PowerShell/CMD):

```powershell
mvnw.cmd package
java -jar target\fujitsu-0.0.1-SNAPSHOT.jar
```

Run the test suite:

```bash
./mvnw test
```

## Configuration
Key settings live in `src/main/resources/application.properties`.

- `spring.datasource.url` — H2 JDBC URL (default: `jdbc:h2:file:./data/fujitsudb`)
- `spring.h2.console.enabled` — H2 console (default: `/h2-console`)
- `weather.import.cron` — cron expression controlling scheduled imports; default `0 15 * * * *` (every hour at HH:15:00)
- `weather.import.url` — XML feed URL (default: Estonian Environment Agency observations feed)

## REST API
**Endpoint**: `GET /api/delivery-fee`

**Query parameters**:
- `city` (required): `Tallinn` | `Tartu` | `Pärnu`
- `vehicleType` (required): `Car` | `Scooter` | `Bike`
- `datetime` (optional): ISO-8601 timestamp (e.g. `2026-03-30T15:45:38Z`). When provided the service uses historical observations from the local database (snapshots created by the scheduled importer), not the live Estonian feed. The service selects the stored observation closest to the requested time (before or after) by default; if no stored observation exists a base-fee-only response is returned.

**Success response (200 OK)**: JSON body with breakdown

```json
{
  "baseFee": 3.0,
  "atef": 0.5,
  "wsef": 0.0,
  "wpef": 1.0,
  "totalFee": 4.5,
  "currency": "EUR",
  "message": "Calculated using weather observation from Pärnu at 2026-03-30T15:45:38"
}
```

**Client errors (400 Bad Request)**:
- Invalid or missing required params
- Invalid `datetime` format — response: `{"error":"Invalid datetime format. Use ISO 8601, e.g. 2001-01-01T15:00:00Z"}`
- Unsupported city / vehicle type — response: `{"error":"..."}` with a clear message
- Forbidden vehicle usage due to extreme weather — response: `{"error":"Usage of selected vehicle type is forbidden due to ..."}`

**Server errors (500 Internal Server Error)**: Generic `{"error":"Internal error"}` is returned for unexpected failures.

### Example requests

No datetime provided, checks current data from the weather api:

```bash
curl 'http://localhost:8080/api/delivery-fee?city=Tallinn&vehicleType=Bike'
```

Historical lookup example:

```bash
curl 'http://localhost:8080/api/delivery-fee?city=Tartu&vehicleType=Bike&datetime=2026-03-30T15:45:38Z'
```

## OpenAPI / Swagger UI
This project includes `springdoc-openapi-starter-webmvc-ui` in `pom.xml` (if present).
When the application is running, the OpenAPI UI is typically available at:

- `http://localhost:8080/swagger-ui/index.html`

OpenAPI JSON may be available at `/v3/api-docs`.

## Database and data
- The importer appends new `weather_observation` rows for each import; entries are never overwritten. The scheduled importer therefore builds the historical archive used by the `datetime` parameter: the REST API reads past observations only from your local DB — the Estonian XML feed itself is a current snapshot and does not provide an archive of past readings.
- The H2 console (if enabled) is available at `/h2-console` (default JDBC URL shown in `application.properties`).

## Tests
- Unit tests: delivery fee calculation logic covered by `DeliveryFeeServiceTest`.
- Controller-level tests: `DeliveryFeeControllerTest` uses MockMvc + controller advice.

Run tests:

```bash
./mvnw test
```

Development was assisted by GitHub Copilot.
