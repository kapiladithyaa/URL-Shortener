# URL Shortener

A URL shortening application built with **Java 21** and **Spring Boot
3.5.0**. It supports automatic short links, custom aliases, expiration
dates, click tracking, an LRU cache, rate limiting, and a dashboard for
link analytics.

```{=html}
<p align="center">
```
`<img src="docs/dashboard.png" alt="URL Shortener dashboard" width="900">`{=html}
```{=html}
</p>
```
```{=html}
<p align="center">
```
`<a href="https://url-shortener-kzw5.onrender.com">`{=html}Live
Demo`</a>`{=html}
```{=html}
</p>
```
## Features

-   **Short URL generation:** Generates compact Base62 codes for
    submitted URLs.
-   **Custom aliases:** Allows aliases containing 3--30 letters, digits,
    hyphens, or underscores. Reserved routes cannot be used.
-   **Link expiration:** Optional expiry from 1 to 365 days.
-   **Duplicate handling:** Reuses an existing non-expiring generated
    short link for the same original URL.
-   **Redirects:** Resolves short codes and responds with an HTTP 302
    redirect.
-   **Click tracking:** Updates click counts in the database.
-   **LRU cache:** Uses an access-ordered `LinkedHashMap` to cache
    resolved links and evict least-recently-used entries when capacity
    is exceeded.
-   **Rate limiting:** Uses a sliding-window rate limiter for URL
    creation.
-   **Dashboard:** Displays link totals, active links, total clicks,
    cache statistics, recent links, and popular links.

## Technology Stack

  Area                  Technology
  --------------------- -------------------------------
  Language              Java 21
  Backend               Spring Boot 3.5.0, Spring Web
  Persistence           Spring Data JPA, Hibernate
  Local database        H2
  Production database   PostgreSQL
  Build                 Maven
  Frontend              HTML, CSS, JavaScript
  Containerization      Docker
  Deployment            Render
  Load testing          Grafana k6
  Testing               Spring Boot Test, JUnit

## Architecture

``` mermaid
flowchart TD
    A[Browser / API Client] --> B[Spring Boot REST Controller]
    B --> C[UrlStore Service]
    C --> D{LRU Cache}
    D -->|Cache hit| E[Check expiry and update clicks]
    D -->|Cache miss| F[URL Mapping Repository]
    F --> G[(H2 locally / PostgreSQL in production)]
    E --> H[HTTP 302 Redirect]
    G --> H
    C --> I[Dashboard and Statistics]
    B --> J[Sliding Window Rate Limiter]
```

### Main backend components

  -----------------------------------------------------------------------
  Component                           Responsibility
  ----------------------------------- -----------------------------------
  `UrlController`                     REST endpoints for shortening,
                                      redirects, statistics, and
                                      dashboard data

  `UrlStore`                          URL validation, alias handling,
                                      expiry, persistence, cache lookup,
                                      and analytics

  `UrlMappingRepository`              Database access through Spring Data
                                      JPA

  `Base62`                            Encodes generated database IDs into
                                      short codes

  `LruCache`                          Synchronized, access-ordered
                                      in-memory cache

  `SlidingWindowRateLimiter`          Tracks requests in a time window

  `RateLimitInterceptor`              Applies request rate limiting

  `GlobalExceptionHandler`            Converts application exceptions
                                      into HTTP error responses
  -----------------------------------------------------------------------

## API

The deployed application is available at:

`https://url-shortener-kzw5.onrender.com`

### 1. Create a short URL

`POST /shorten`

Request body:

``` json
{
  "url": "https://example.com",
  "customAlias": "my-link",
  "expiresInDays": 7
}
```

`customAlias` and `expiresInDays` can be omitted when not needed.

Example using curl:

``` bash
curl -X POST "http://localhost:8080/shorten" \
  -H "Content-Type: application/json" \
  -d '{"url":"https://example.com","customAlias":"my-link","expiresInDays":7}'
```

Successful response: **201 Created**

``` json
{
  "code": "my-link",
  "shortUrl": "http://localhost:8080/my-link"
}
```

### 2. Redirect to the original URL

`GET /{code}`

Example:

``` bash
curl -i "http://localhost:8080/my-link"
```

A valid, active short link responds with **302 Found** and a `Location`
header containing the original URL.

### 3. Get link statistics

`GET /stats/{code}`

Returns the link's code, original URL, creation time, expiry time, and
click count.

### 4. Get cache statistics

`GET /cache/stats`

Returns cache size, hits, and misses.

### 5. Dashboard endpoints

  -----------------------------------------------------------------------
  Method                  Endpoint                Description
  ----------------------- ----------------------- -----------------------
  GET                     `/dashboard/summary`    Total links, active
                                                  links, total clicks,
                                                  and cache statistics

  GET                     `/dashboard/links`      Up to 50 most recently
                                                  created links

  GET                     `/dashboard/top`        Up to 5 links ordered
                                                  by click count
  -----------------------------------------------------------------------

## Run Locally

### Prerequisites

-   Java 21
-   Maven 3.9+ (or use the Maven wrapper if one is added to the project)

### 1. Clone the repository

``` bash
git clone https://github.com/kapiladithyaa/URL-Shortener.git
cd URL-Shortener/url-shortener
```

### 2. Run the application

``` bash
mvn spring-boot:run
```

The application starts on:

`http://localhost:8080`

The default local configuration uses a file-based H2 database at
`./data/urlshortener`.

### 3. Open the application

Visit `http://localhost:8080` in your browser.

The H2 console is enabled in the local configuration at:

`http://localhost:8080/h2-console`

Use the JDBC URL configured in
`src/main/resources/application.properties`. Do not enable the H2
console in a public production deployment.

## Configuration

Local settings are in `src/main/resources/application.properties`.
Production settings are in
`src/main/resources/application-prod.properties`.

The production database connection is supplied through environment
variables. Configure these in your deployment environment; **do not
commit database credentials or secrets**.

  Environment variable           Purpose
  ------------------------------ ----------------------------------------------------------
  `SPRING_DATASOURCE_URL`        Production JDBC connection URL
  `SPRING_DATASOURCE_USERNAME`   Database username
  `SPRING_DATASOURCE_PASSWORD`   Database password
  `PORT`                         Port supplied by the hosting platform (defaults to 8080)

The application also supports configuration properties for the
URL-shortening rate limit and cache capacity. The local defaults are a
maximum of 10 shorten requests per 60 seconds and a cache capacity of
1,000 entries.

## Docker

Build the image from the Spring Boot project directory:

``` bash
docker build -t url-shortener:1.0 .
```

Run the container:

``` bash
docker run --name url-shortener -p 8080:8080 url-shortener:1.0
```

For production use, provide the PostgreSQL environment variables
securely through your deployment platform or a local environment file
that is **not committed**. The Docker image uses the production Spring
profile.

## Deployment

The application is deployed on **Render**, with **Neon PostgreSQL** used
for production persistence.

Live application: https://url-shortener-kzw5.onrender.com

The production database credentials are configured as environment
variables in the hosting service and are not stored in this repository.

## Load Testing

Load tests were run locally against the local Spring Boot application
using **k6**, with 50 virtual users and a 60-second staged test. The
application was configured with a high URL-creation rate-limit threshold
for the benchmark so that rate limiting would not dominate the results.

  Metric                        Default cache configuration   Cache capacity set to 1
  --------------------------- ----------------------------- -------------------------
  Virtual users (maximum)                                50                        50
  Test stage duration                            60 seconds                60 seconds
  HTTP requests                                     150,993                   102,271
  Throughput                          2,402.65 requests/sec     1,622.98 requests/sec
  Average latency                                  16.45 ms                  24.39 ms
  Median latency                                   16.79 ms                  25.89 ms
  p95 latency                                      31.91 ms                  39.23 ms
  HTTP request failure rate                           0.00%                     0.00%
  Checks passed                                        100%                      100%

Both runs passed the configured k6 thresholds: p95 response time below
300 ms and HTTP request failure rate below 1%.

**Benchmark note:** The second run used a cache capacity of 1; it was
not a fully disabled cache. These are two separate local runs, so the
comparison is indicative rather than a controlled performance study.
Results depend on the development machine and local test conditions.
They should not be interpreted as production capacity or a guarantee of
throughput on Render.

To run the load test locally:

``` bash
cd loadtest
k6 run loadtest.js
```

The script defaults to `http://localhost:8080`. To target another test
instance, set `BASE_URL` in the environment before running k6. Do not
run high-volume load tests against the public free-tier deployment.

## Tests

The repository includes tests covering Base62 encoding, dashboard
behavior, LRU cache behavior, rate limiting, the sliding-window limiter,
URL controller behavior, and URL store behavior.

Run the test suite from the `url-shortener` directory:

``` bash
mvn test
```

## Current Limitations and Possible Improvements

-   The LRU cache and rate limiter are in-memory and local to an
    application instance. A distributed cache and limiter (for example,
    Redis) would be needed for consistent behavior across multiple
    instances.
-   Click counts are updated in the database during redirects. Batching
    or asynchronous aggregation could reduce database write pressure at
    higher traffic.
-   Database schema changes currently use Hibernate `ddl-auto=update`; a
    migration tool such as Flyway could provide more controlled schema
    evolution.
-   The application does not currently include user accounts or per-user
    link management.

## Repository Structure

``` text
URL-Shortener/
├── .github/
├── docs/
│   └── dashboard.png
├── url-shortener/
│   ├── loadtest/
│   │   └── loadtest.js
│   ├── src/
│   │   ├── main/
│   │   │   ├── java/com/kapiladithyaa/
│   │   │   └── resources/
│   │   └── test/
│   ├── Dockerfile
│   └── pom.xml
├── .gitignore
└── README.md
```

## Author

**Kapiladithyaa P.**

-   GitHub: [@kapiladithyaa](https://github.com/kapiladithyaa)
-   Project repository:
    [URL-Shortener](https://github.com/kapiladithyaa/URL-Shortener)
