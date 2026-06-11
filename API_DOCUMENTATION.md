# Part 2: API Design Documentation

## Base URL

```
http://localhost:8080/api/v1
```

## Authentication

No authentication required (assessment scope).

---

## Country API

### Search Countries

Search, filter, paginate, and sort countries.

```
GET /api/v1/countries
```

**Query Parameters:**

| Parameter   | Type    | Required | Default    | Description                              |
|-------------|---------|----------|------------|------------------------------------------|
| `name`      | String  | No       | -          | Partial country name (case-insensitive)  |
| `continent` | String  | No       | -          | Continent code filter (e.g., "AF", "EU") |
| `currency`  | String  | No       | -          | Currency ISO code filter (e.g., "KES")   |
| `language`  | String  | No       | -          | Language ISO code filter (e.g., "eng")   |
| `page`      | Integer | No       | 0          | Page number (0-indexed)                  |
| `size`      | Integer | No       | 20         | Page size                                |
| `sort`      | String  | No       | name,asc   | Sort field and direction                 |

**Response: 200 OK**

```json
{
  "content": [
    {
      "isoCode": "KE",
      "name": "Kenya",
      "capitalCity": "Nairobi",
      "phoneCode": "+254",
      "flagUrl": "http://www.oorsprong.org/WebSamples.CountryInfo/Flags/Kenya.jpg",
      "continent": {
        "code": "AF",
        "name": "Africa"
      },
      "currency": {
        "isoCode": "KES",
        "name": "Shilling"
      },
      "languages": [
        {
          "isoCode": "swa",
          "name": "Swahili"
        },
        {
          "isoCode": "eng",
          "name": "English"
        }
      ]
    }
  ],
  "pageable": {
    "pageNumber": 0,
    "pageSize": 20,
    "sort": {
      "sorted": true,
      "unsorted": false,
      "empty": false
    }
  },
  "totalElements": 1,
  "totalPages": 1,
  "last": true,
  "first": true,
  "size": 20,
  "number": 0,
  "numberOfElements": 1,
  "empty": false
}
```

**Example Requests:**

```bash
# Search by name
curl "http://localhost:8080/api/v1/countries?name=ken"

# Filter by continent
curl "http://localhost:8080/api/v1/countries?continent=AF"

# Filter by currency
curl "http://localhost:8080/api/v1/countries?currency=KES"

# Filter by language
curl "http://localhost:8080/api/v1/countries?language=eng"

# Combined filters with pagination
curl "http://localhost:8080/api/v1/countries?continent=EU&language=eng&page=0&size=10&sort=name,desc"

# Sort by capital city
curl "http://localhost:8080/api/v1/countries?sort=capitalCity,asc"
```

---

### Get Country by ISO Code

```
GET /api/v1/countries/{isoCode}
```

**Path Parameters:**

| Parameter | Type   | Description                |
|-----------|--------|----------------------------|
| `isoCode` | String | ISO country code (e.g., "KE") |

**Response: 200 OK**

```json
{
  "isoCode": "KE",
  "name": "Kenya",
  "capitalCity": "Nairobi",
  "phoneCode": "+254",
  "flagUrl": "http://www.oorsprong.org/WebSamples.CountryInfo/Flags/Kenya.jpg",
  "continent": {
    "code": "AF",
    "name": "Africa"
  },
  "currency": {
    "isoCode": "KES",
    "name": "Shilling"
  },
  "languages": [
    {
      "isoCode": "swa",
      "name": "Swahili"
    }
  ]
}
```

**Response: 404 Not Found**

```json
{
  "status": 404,
  "error": "Not Found",
  "message": "Country not found with ISO code: XX",
  "timestamp": "2024-01-15T10:30:00"
}
```

---

### Get Countries by Currency

```
GET /api/v1/countries/currency/{currencyCode}
```

**Path Parameters:**

| Parameter      | Type   | Description                     |
|----------------|--------|---------------------------------|
| `currencyCode` | String | Currency ISO code (e.g., "KES") |

**Response: 200 OK**

```json
[
  {
    "isoCode": "KE",
    "name": "Kenya",
    "capitalCity": "Nairobi",
    "phoneCode": "+254",
    "continent": { "code": "AF", "name": "Africa" },
    "currency": { "isoCode": "KES", "name": "Shilling" },
    "languages": []
  }
]
```

---

## Reference Data API

### List All Continents

```
GET /api/v1/continents
```

**Response: 200 OK**

```json
[
  { "code": "AF", "name": "Africa" },
  { "code": "AN", "name": "Antarctica" },
  { "code": "AS", "name": "Asia" },
  { "code": "EU", "name": "Europe" },
  { "code": "NA", "name": "North America" },
  { "code": "OC", "name": "Oceania" },
  { "code": "SA", "name": "South America" }
]
```

### List All Currencies

```
GET /api/v1/currencies
```

**Response: 200 OK**

```json
[
  { "isoCode": "KES", "name": "Shilling" },
  { "isoCode": "USD", "name": "Dollar" },
  { "isoCode": "EUR", "name": "Euro" }
]
```

### List All Languages

```
GET /api/v1/languages
```

**Response: 200 OK**

```json
[
  { "isoCode": "eng", "name": "English" },
  { "isoCode": "swa", "name": "Swahili" },
  { "isoCode": "fra", "name": "French" }
]
```

---

## Admin API

### Trigger Data Sync

Manually triggers a full data re-synchronization from the SOAP provider.

```
POST /api/v1/admin/sync
```

**Response: 200 OK**

```json
{
  "status": "SUCCESS",
  "countriesSynced": 246,
  "durationMs": 185000,
  "errorMessage": null,
  "lastSyncTime": "2024-01-15T10:30:00",
  "syncInProgress": false
}
```

**Response: 200 OK (Already Running)**

```json
{
  "status": "IN_PROGRESS",
  "countriesSynced": null,
  "durationMs": null,
  "errorMessage": null,
  "lastSyncTime": "2024-01-15T10:30:00",
  "syncInProgress": true
}
```

### Get Sync Status

```
GET /api/v1/admin/sync/status
```

**Response: 200 OK**

```json
{
  "status": "SUCCESS",
  "countriesSynced": 246,
  "durationMs": 185000,
  "errorMessage": null,
  "lastSyncTime": "2024-01-15T10:30:00",
  "syncInProgress": false
}
```

---

## Health & Monitoring

### Health Check

```
GET /actuator/health
```

**Response: 200 OK**

```json
{
  "status": "UP",
  "components": {
    "circuitBreakers": {
      "status": "UP",
      "details": {
        "soapService": { "state": "CLOSED", "failureRate": "-1.0%" }
      }
    },
    "db": { "status": "UP" },
    "diskSpace": { "status": "UP" }
  }
}
```

### Prometheus Metrics

```
GET /actuator/prometheus
```

Returns Prometheus-format metrics for scraping.

---

## Error Responses

All errors follow a consistent format:

```json
{
  "status": 400,
  "error": "Bad Request",
  "message": "Description of what went wrong",
  "timestamp": "2024-01-15T10:30:00"
}
```

| Status Code | Scenario                           |
|-------------|------------------------------------|
| 400         | Invalid request parameters         |
| 404         | Country/resource not found         |
| 500         | Internal server error              |
