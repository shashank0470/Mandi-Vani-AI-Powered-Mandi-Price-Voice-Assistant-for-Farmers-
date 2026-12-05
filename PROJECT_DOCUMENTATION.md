# Mandi Vani — Complete Project Documentation

**Project Name:** Mandi Vani — AI-Powered Mandi Price Voice Assistant for Farmers  
**Location:** `C:\Users\sumit.SHASHANK\Desktop\Project\Mandi\mandi-price-assistant-java`  
**Language:** Java 21  
**Framework:** Spring Boot 3.3.13  
**Build Tool:** Apache Maven 3.10.2  
**Database:** None (in-memory, file-based saved records)  
**Frontend:** HTML5 + CSS3 + JavaScript (Bootstrap 5.3.2)  
**Data Source:** Agmarknet (data.gov.in) + local saved snapshot  
**Version:** 1.0.0  
**GitHub Repository:** https://github.com/shashank0470/Mandi-Vani-AI-Powered-Mandi-Price-Voice-Assistant-for-Farmers-.git  
**Git Branch:** `main`

---

## 1. PROJECT OVERVIEW

### 1.1 What is Mandi Vani?

Mandi Vani is a production-ready, AI-powered Mandi Price Voice Assistant for farmers. It is a Java Spring Boot 3 / Java 21 web application that provides today's agricultural mandi (market) prices for vegetables across **30+ states in India**.

Farmers often sell at the nearest mandi without knowing that a mandi further away may pay more today. Agmarknet prices are public on data.gov.in but are hard to use on a basic phone. Mandi Vani lets farmers ask by **voice or text** in English, Hindi, or Marathi and instantly get today's prices plus the best-paying nearby mandi.

### 1.2 Key User Scenario

**Farmer says:** "potato, tomato and cabbage and onion in Pune"

**App responds with prices for ALL crops in one response, each with:**
- Modal, min, max price per quintal
- Data date
- Best nearby mandi
- Distance from base town
- Price trend (up/down/stable)

**Multi-crop example:** Farmer asks for "onion, tomato, potato, cabbage, brinjal" and gets price cards for ALL crops in one response.

---

## 2. BUG FIXES SUMMARY

The following bugs were identified and fixed in this project:

| # | Bug | Root Cause | Fix Applied |
|---|-----|-----------|-------------|
| 1 | **API not working** — "सर्वर से संपर्क नहीं हो सका" error | Saved data mode forced ON by default; `.env` API key never loaded by Spring; `no_key` guard blocked requests before reaching API service | Changed `mandi.use-saved-data` default to `false`; added `DotenvLoader` (`EnvironmentPostProcessor`) to read `.env` file; removed `no_key` early return from `ask()` and `askMulti()` |
| 2 | **Microphone not clicking** — voice button got stuck disabled | `isFetching` flag could get stuck `true` after a failed API request; `SpeechRecognition` requires secure context | Added `resetButtons()` function called in all error/recovery paths; added `window.onerror` and `unhandledrejection` safety nets; added `isSecureContext()` check for localhost |
| 3 | **Uncaught TypeError in renderLabels** — `Cannot set properties of null` | `renderLabels()` called before all DOM elements existed; `document.getElementById()` returned null | Made `renderLabels()` defensive with null-check helper `setText()` |
| 4 | **UI labels showing raw HTML** — `<span id=...>` text visible in placeholders | `placeholder` attributes contained HTML tags instead of plain text | Replaced HTML in placeholder attributes with plain text strings |
| 5 | **API key not loading from `.env`** | Spring Boot never read `.env` files; `@Value("${DATA_GOV_API_KEY:}")` always empty | Created `DotenvLoader.java` implementing `EnvironmentPostProcessor`; registered in `spring.factories` |
| 6 | **Hardcoded state — Maharashtra only** | `AgmarknetService` had `static final String STATE = "Maharashtra"` hardcoded | Changed to configurable `mandi.api.state` parameter; `fetchPrices(crop, state)` accepts state parameter |
| 7 | **Cache overwrites between states** | Cache filename used only crop name | Changed `cacheFile(crop, state)` to include state: `Gujarat_Onion.json`, `Maharashtra_Onion.json` |

---

## 3. TECHNOLOGY STACK

| Layer | Technology | Version | Purpose |
|-------|-----------|---------|---------|
| Language | Java | 21 LTS | Main application language |
| Framework | Spring Boot | 3.3.13 | Web application framework |
| Web Server | Embedded Tomcat | 10.1.42 | HTTP server |
| Build Tool | Apache Maven | 3.10.2 | Dependency management & build |
| Testing | JUnit 5 + AssertJ | via spring-boot-starter-test | Unit & integration tests |
| UI Frontend | HTML5 + CSS3 + JavaScript | — | Browser-based user interface |
| UI Framework | Bootstrap 5.3.2 | — | Responsive CSS framework |
| Icons | Bootstrap Icons 1.11.1 | — | UI icons |
| Fonts | Google Fonts (Poppins) | — | Typography |
| Container | Docker | — | Containerization (optional) |
| CI/CD | GitHub Actions | — | Automated testing & build |

---

## 4. PROJECT STRUCTURE

```
mandi-price-assistant-java/
├── pom.xml                              # Maven build configuration
├── Dockerfile                           # Multi-stage Docker build
├── docker-compose.yml                   # Docker Compose for deployment
├── .gitignore                           # Git ignore rules
├── .env                                 # Local environment variables (NOT committed)
├── mvnw / mvnw.cmd                      # Maven Wrapper scripts
├── README.md                            # Project documentation
├── PROJECT_DOCUMENTATION.md             # This file — complete documentation
├── src/
│   ├── main/
│   │   ├── java/
│   │   │   └── com/example/mandi/
│   │   │       ├── MandiApplication.java          # Spring Boot entry point
│   │   │       ├── config/
│   │   │       │   ├── AppConfig.java             # RestClient & WebClient beans
│   │   │       │   ├── SmartPortInitializer.java  # Auto port fallback (5000 → 5001-5010)
│   │   │       │   ├── DotenvLoader.java          # Loads .env into Spring env
│   │   │       │   └── CorsConfig.java            # CORS support
│   │   │       ├── controller/
│   │   │       │   ├── AskController.java         # All HTTP endpoints
│   │   │       │   └── AdvisoryController.java    # AI advisory endpoint
│   │   │       ├── exception/
│   │   │       │   └── GlobalExceptionHandler.java # Consistent JSON error responses
│   │   │       ├── model/
│   │   │       │   ├── AskRequest.java            # Request DTO (text, lang, base, max_km, state)
│   │   │       │   ├── Mandi.java                 # Mandi location record
│   │   │       │   └── PriceRecord.java           # Price data record
│   │   │       └── service/
│   │   │           ├── AgmarknetService.java      # data.gov.in API client (multi-state)
│   │   │           ├── AiService.java             # AI/LLM integration (Gemini support)
│   │   │           ├── MatcherService.java        # Crop/mandi name matching (EN/HI/MR)
│   │   │           ├── MandiCatalog.java          # Loads mandis.json + saved records
│   │   │           ├── PriceService.java          # Core pricing logic
│   │   │           ├── PriceHistoryService.java   # In-memory trend analysis
│   │   │           ├── HardcodedPriceService.java # Hardcoded price data (fallback)
│   │   │           └── StateTownCommodityService.java # Dropdown data service
│   │   └── resources/
│   │       ├── application.properties             # All configuration
│   │       ├── META-INF/
│   │       │   └── spring.factories               # Registers DotenvLoader & SmartPortInitializer
│   │       ├── static/
│   │       │   └── index.html                     # Complete UI (HTML/CSS/JS)
│   │       ├── mandis.json                        # 17 Maharashtra mandi locations
│   │       ├── mandi-data.json                    # 30+ states, districts, markets, commodities
│   │       └── saved-records.json                 # Price snapshot data (fallback)
│   └── test/
│       └── java/
│           └── com/example/mandi/
│               ├── service/
│   │           ├── MatcherServiceTest.java    # Crop/mandi matching tests
│   │           ├── MandiCatalogTest.java      # Catalog & data tests
│   │           ├── PriceHistoryServiceTest.java # Trend computation tests
│   │           └── AgmarknetServiceStateTest.java # Multi-state API tests
│   │           └── controller/
│   │               └── AskControllerIntegrationTest.java # Endpoint integration tests
```

---

## 5. DATA FILES

### 5.1 `mandis.json`
17 mandi locations in Maharashtra with name, lat, lon, district, and aliases (English/Hindi/Marathi).

### 5.2 `mandi-data.json`
Complete data for **30+ Indian states** including:
- All districts per state
- All mandi/market names per district
- All commodities (vegetables/crops) per state
- Total: ~30 states, hundreds of markets, 100+ commodities

### 5.3 `saved-records.json`
Price snapshot data for crops:
- Onion, Tomato, Potato, Cabbage, Brinjal
- Dated Nov-Dec 2026
- Sweet Potato records kept separate from Potato (exact crop-name filter)

---

## 6. CONFIGURATION REFERENCE

### 6.1 `application.properties`

| Property | Env Var | Default | Description |
|----------|---------|---------|-------------|
| `server.port` | `PORT` | `5000` | HTTP server port |
| `server.servlet.context-path` | `SERVER_CONTEXT_PATH` | (empty) | Servlet context path |
| `mandi.use-saved-data` | `MANDI_USE_SAVED_DATA` | `false` | Use saved snapshot vs live API |
| `mandi.api.base-url` | — | `https://api.data.gov.in/resource/...` | Agmarknet resource URL |
| `mandi.api.state` | `MANDI_API_STATE` | `Maharashtra` | Default state for price lookup |
| `mandi.api.cache-seconds` | `MANDI_CACHE_SECONDS` | `21600` | Cache TTL (6 hours) |
| `mandi.api.connect-timeout-seconds` | `MANDI_CONNECT_TIMEOUT` | `10` | API connect timeout |
| `mandi.api.read-timeout-seconds` | `MANDI_READ_TIMEOUT` | `15` | API read timeout |
| `mandi.api.max-retries` | `MANDI_MAX_RETRIES` | `3` | Retry count on transient failure |
| `mandi.api.page-size` | `MANDI_PAGE_SIZE` | `1000` | Records per API page |
| `mandi.ai.provider` | `MANDI_AI_PROVIDER` | `gemini` | `openai`, `gemini`, `groq`, or `none` |
| `mandi.ai.api-key` | `MANDI_AI_API_KEY` | — | LLM API key |
| `mandi.ai.model` | `MANDI_AI_MODEL` | `gemini-1.5-flash` | LLM model name |
| `mandi.ai.base-url` | `MANDI_AI_BASE_URL` | `https://generativelanguage.googleapis.com/v1beta` | AI provider base URL |
| `mandi.app.default-base` | `MANDI_DEFAULT_BASE` | `Pune` | Default base town |
| `mandi.app.default-max-km` | `MANDI_DEFAULT_MAX_KM` | `50` | Default max distance |
| `mandi.app.max-crops-per-query` | `MANDI_MAX_CROPS_PER_QUERY` | `5` | Max crops per batch query |
| `mandi.use-hardcoded-data` | `MANDI_USE_HARDCODED_DATA` | `false` | Use hardcoded data for testing |

### 6.2 Environment Variables (Production)

```bash
export DATA_GOV_API_KEY="your_data_gov_key"
export MANDI_USE_SAVED_DATA="false"
export MANDI_AI_PROVIDER="gemini"
export MANDI_AI_API_KEY="your_gemini_api_key"
export MANDI_AI_MODEL="gemini-1.5-flash"
export PORT="5000"
```

### 6.3 `.env` File (Local Development)

The `.env` file is automatically loaded by `DotenvLoader` at startup. Never commit real secrets.

```
DATA_GOV_API_KEY=your_data_gov_key_here
MANDI_AI_PROVIDER=gemini
MANDI_AI_API_KEY=your_gemini_api_key_here
MANDI_AI_MODEL=gemini-1.5-flash
```

---

## 7. API ENDPOINTS

### 7.1 Price Query Endpoints

| Method | Endpoint | Description |
|--------|----------|-------------|
| `GET` | `/api/ask?text=...&lang=...&base=...&max_km=...&state=...` | Single crop price query (browser-testable) |
| `POST` | `/api/ask` | Single crop price query (JSON body) |
| `GET` | `/api/ask-multi?text=...&lang=...&base=...&max_km=...&state=...` | Multi-crop batch query (browser-testable) |
| `POST` | `/api/ask-multi` | Multi-crop batch query (JSON body, 1–5 crops) |

**Request Body (POST):**
```json
{
  "text": "onion, tomato, potato price Pune",
  "lang": "en",
  "base": "Pune",
  "max_km": 50,
  "state": "Maharashtra"
}
```

**Response (BatchAskOutcome):**
```json
{
  "status": "ok",
  "reply": "Potato at Pune: Rs 1600/quintal... Tomato at Pune: Rs 1400/quintal...",
  "results": [
    {
      "status": "ok",
      "crop": "Potato",
      "market": "Pune",
      "modal_price": 1600.0,
      "min_price": 1000.0,
      "max_price": 2200.0,
      "arrival_date": "12/11/2026",
      "best_mandi": "Pune",
      "best_modal": 1600.0,
      "best_km": 0,
      "base": "Pune",
      "trend": "no_history"
    }
  ],
  "base": "Pune"
}
```

### 7.2 Dropdown Data Endpoints

| Method | Endpoint | Description |
|--------|----------|-------------|
| `GET` | `/api/states` | List all states |
| `GET` | `/api/districts/{state}` | Districts for a state |
| `GET` | `/api/markets/{state}/{district}` | Markets (towns) for a state+district |
| `GET` | `/api/commodities/{state}` | Commodities (vegetables) for a state |
| `GET` | `/api/translate/state/{state}?lang=en\|hi\|mr` | Translated state name |
| `GET` | `/api/translate/commodity/{commodity}?lang=en\|hi\|mr` | Translated commodity name |

### 7.3 Other Endpoints

| Method | Endpoint | Description |
|--------|----------|-------------|
| `GET` | `/api/mandis` | List of mandi names (sorted) |
| `GET` | `/api/crops` | Crops with available data |
| `GET` | `/api/examples` | Example farmer questions by language |
| `POST` | `/api/advisory` | AI crop advisory ("sell now or wait?") |
| `GET` | `/api/ai/status` | AI provider status |
| `GET` | `/actuator/health` | Application health |
| `GET` | `/actuator/info` | Application info |
| `GET` | `/actuator/metrics` | Application metrics |
| `GET` | `/` | UI (index.html) |

---

## 8. UI FEATURES

### 8.1 Dropdown Interface (Cascading)

**State → District → Market/Town → Vegetable**

- All four dropdowns are **searchable** (type to filter)
- All four dropdowns **open on click** (show all options)
- **Vegetable dropdown supports multi-select** — click multiple vegetables, they appear as chips with remove buttons
- Dropdowns are **cascading**: selecting a state loads its districts; selecting a district loads its markets; selecting a state loads its vegetables
- All dropdown items translate to the selected language (English / हिन्दी / मराठी)

### 8.2 Voice Input & Output

- **Speech-to-Text:** Browser `SpeechRecognition` API (Chrome/Edge)
- **Text-to-Speech:** Browser `SpeechSynthesis` API
- Microphone button opens on click, speaks when question is detected
- Auto-stops after 8 seconds if no speech detected
- Microphone permission handling with user-friendly error messages

### 8.3 Multi-Language Support

| Language | Code | UI Text | Dropdown Items |
|----------|------|---------|----------------|
| English | `en` | ✅ | ✅ (translated via API) |
| Hindi | `hi` | ✅ | ✅ (translated via API) |
| Marathi | `mr` | ✅ | ✅ (translated via API) |

### 8.4 Responsive Design

- Mobile-first design
- Works on phones and desktops
- Bootstrap 5.3.2 framework
- Poppins font from Google Fonts

---

## 9. ARCHITECTURE

### 9.1 Request Flow

```
User (UI) → AskController → PriceService → AgmarknetService → data.gov.in API
                                             → MandiCatalog (saved records)
                                             → MatcherService (crop/mandi matching)
                                             → PriceHistoryService (trends)
                                             → AiService (advisory, optional)
```

### 9.2 Service Responsibilities

| Service | Responsibility |
|---------|---------------|
| `MandiApplication` | Spring Boot entry point |
| `AppConfig` | Bean configuration (RestClient, WebClient) |
| `SmartPortInitializer` | Auto port fallback (5000 → 5001-5010) |
| `DotenvLoader` | Loads `.env` into Spring environment |
| `AskController` | HTTP endpoints for price queries |
| `AdvisoryController` | AI advisory endpoint |
| `GlobalExceptionHandler` | Consistent JSON error responses |
| `PriceService` | Core pricing logic (per-crop evaluation) |
| `AgmarknetService` | data.gov.in API client (multi-state, retries, cache) |
| `MandiCatalog` | Loads mandis.json + saved-records.json |
| `MatcherService` | Crop/mandi name matching (EN/HI/MR, fuzzy matching) |
| `PriceHistoryService` | In-memory price trend analysis |
| `HardcodedPriceService` | Hardcoded price data (fallback/testing) |
| `AiService` | AI/LLM integration (optional, supports Gemini & OpenAI) |
| `StateTownCommodityService` | Dropdown data service (30+ states) |

### 9.3 Resilience Features

- Configurable connect/read timeouts
- Automatic retry with exponential backoff
- Pagination through all API records
- Local cache with TTL
- Stale cache fallback when API is down
- Saved snapshot final fallback
- Graceful handling when API key is missing
- Sweet Potato excluded from Potato results (exact crop-name filter)

---

## 10. HOW TO BUILD AND RUN

### 10.1 Prerequisites

- Java 21 (or use Maven Wrapper)
- Maven (or use `./mvnw` / `mvnw.cmd`)

### 10.2 Run Locally (Saved Data Mode — No API Key Needed)

```powershell
cd C:\Users\sumit.SHASHANK\Desktop\Project\Mandi\mandi-price-assistant-java
./mvnw.cmd spring-boot:run
# Open: http://localhost:5000
```

### 10.3 Run Locally (Live API Mode — API Key Required)

```powershell
$env:DATA_GOV_API_KEY="your_key_here"
$env:MANDI_USE_SAVED_DATA="false"
$env:MANDI_AI_PROVIDER="gemini"
$env:MANDI_AI_API_KEY="your_gemini_api_key"
$env:MANDI_AI_MODEL="gemini-1.5-flash"
./mvnw.cmd spring-boot:run
```

### 10.4 Run with Docker

```bash
docker build -t mandi-vani .
docker run -p 5000:5000 mandi-vani
```

### 10.5 Run with Docker Compose

```bash
docker-compose up
```

### 10.6 Run Tests

```powershell
./mvnw.cmd test
```

**Expected:** 35 tests, 0 failures, 0 errors

### 10.7 Build JAR

```powershell
./mvnw.cmd clean package -DskipTests
```

**Output:** `target/mandi-price-assistant-1.0.0.jar`

---

## 11. TESTING

### 11.1 Test Files (35 total)

| Test Class | Tests | Description |
|------------|-------|-------------|
| `MatcherServiceTest` | 14 | Crop/mandi matching (EN/HI/MR), multi-crop detection, fuzzy matching |
| `MandiCatalogTest` | 9 | Catalog size, market resolution, saved records, Sweet Potato exclusion |
| `PriceHistoryServiceTest` | 5 | Trend computation (up/down/stable), history retrieval |
| `AgmarknetServiceStateTest` | 2 | Multi-state API URL, cache filename includes state |
| `AskControllerIntegrationTest` | 5 | `/api/mandis`, `/api/crops`, `/api/ask`, `/api/ask-multi` (multi-crop & no-crop) |

### 11.2 Test Coverage

- Crop matching in English, Hindi, Marathi
- Multi-crop detection and ordering by mention
- Mandi matching with fuzzy fallback
- Haversine distance calculation
- Market resolution (exact, case-insensitive, district fallback)
- Sweet Potato excluded from Potato results
- Price trend computation (up/down/stable)
- Multi-state API URL construction
- Cache filename includes state
- All API endpoints return correct status codes

---

## 12. KNOWN LIMITATIONS

| # | Limitation | Priority | Notes |
|---|-----------|----------|-------|
| 1 | Price history is in-memory (lost on restart) | P0 | Add PostgreSQL for persistence |
| 2 | No scheduled daily snapshot job | P1 | Add `@Scheduled` job for Agmarknet |
| 3 | No integration tests for UI | P1 | Add Selenium/Cypress tests |
| 4 | No rate limiting / CORS / security headers | P1 | Add Spring Security for production |
| 5 | AI provider optional, not configured by default | P2 | Configure OpenAI/Gemini key for AI features |
| 6 | Only Maharashtra in original `mandis.json` | P2 | Other states in `mandi-data.json` |
| 7 | No SMS/USSD for basic phones | P2 | Add Twilio/Msg91 integration |
| 8 | No price forecast model | P2 | Add Python microservice |
| 9 | Data is stale when saved-data mode is on | P3 | Enable live API with real API key |

---

## 13. SECURITY CONSIDERATIONS

| Item | Status | Details |
|------|--------|---------|
| API key hardcoded | ❌ FIXED | Removed from code, uses `.env` + env var only |
| Input validation | ✅ | `@Valid` on `AskRequest` with field constraints |
| XSS protection | ✅ | `escapeHtml()` in frontend |
| Error stack traces | ✅ | `GlobalExceptionHandler` prevents leakage |
| CORS | ✅ | `CorsConfig.java` allows cross-origin |
| Rate limiting | ❌ | Not implemented — add for production |
| HTTPS | ❌ | Use reverse proxy in production |
| SQL injection | ✅ | No database used (in-memory only) |

---

## 14. FUTURE CHANGE GUIDE

### 14.1 To Add a New State
1. Add state entry to `mandi-data.json` with districts, markets, and commodities
2. Add state translation to `StateTownCommodityService.java`
3. Add state translation to `README.md`
4. Test `/api/states`, `/api/districts/{state}`, `/api/markets/{state}/{district}`, `/api/commodities/{state}`

### 14.2 To Add a New Mandi
1. Add entry to the appropriate state's districts in `mandi-data.json`
2. Test `/api/markets/{state}/{district}`

### 14.3 To Add a New Commodity
1. Add commodity to the appropriate state's commodities list in `mandi-data.json`
2. Add commodity translation to `StateTownCommodityService.java`

### 14.4 To Enable Live API
1. Get API key from https://api.data.gov.in/
2. Set `DATA_GOV_API_KEY` env var
3. Set `MANDI_USE_SAVED_DATA=false`
4. Restart app

### 14.5 To Add AI Features (Gemini)
1. Get API key from https://aistudio.google.com/app/apikey
2. Set `MANDI_AI_PROVIDER=gemini`
3. Set `MANDI_AI_API_KEY` 
4. Set `MANDI_AI_MODEL=gemini-1.5-flash`
5. AI advisory will appear in UI automatically

---

## 15. FILE CHANGELOG (This Project)

### Bug Fixes
1. `application.properties` — Changed `mandi.use-saved-data` default from `true` to `false`
2. `PriceService.java` — Removed `no_key` early return from `ask()` and `askMulti()`
3. `PriceService.java` — Added `defaultState` field and `state` parameter to `ask()`, `askMulti()`, `evaluateCrop()`
4. `AgmarknetService.java` — Removed hardcoded `STATE = "Maharashtra"`; added `defaultState` field; changed `fetchPrices(crop)` to `fetchPrices(crop, state)`; URL now uses parameterized state; cache filename includes state
5. `DotenvLoader.java` — **NEW** — `EnvironmentPostProcessor` that reads `.env` file
6. `spring.factories` — Registered `DotenvLoader`
7. `index.html` — Fixed placeholder HTML tags → plain text
8. `index.html` — Added `resetButtons()` safety net for mic button
9. `index.html` — Added `window.onerror` / `unhandledrejection` handlers

### Features Added
10. `StateTownCommodityService.java` — **NEW** — Dropdown data service for 30+ states
11. `mandi-data.json` — **NEW** — Complete state/district/market/commodity data
12. `AskController.java` — Added 6 dropdown API endpoints (`/api/states`, `/api/districts/{state}`, `/api/markets/{state}/{district}`, `/api/commodities/{state}`, `/api/translate/state/{state}`, `/api/translate/commodity/{commodity}`)
13. `AskController.java` — Added GET query-param support to `/api/ask` and `/api/ask-multi`
14. `AskController.java` — Added `state` parameter to all endpoints
15. `index.html` — Replaced single town dropdown with cascading State → District → Market → Vegetable dropdowns
16. `index.html` — All dropdowns are searchable and open on click
17. `index.html` — Multi-select vegetable with chips/tags and remove buttons
18. `index.html` — Dropdown items translate to selected language
19. `CorsConfig.java` — **NEW** — CORS support for frontend
20. `AskControllerIntegrationTest.java` — **NEW** — 5 integration tests for API endpoints
21. `AiService.java` — Updated to support Gemini API (generateContent endpoint) with fallback to OpenAI format
22. `AppConfig.java` — Updated default AI base URL to Gemini endpoint
23. `application.properties` — Updated default model to `gemini-1.5-flash` and base URL to Gemini endpoint

---

## 16. IMPORTANT FILE PATHS

| File | Purpose |
|------|---------|
| `src/main/java/com/example/mandi/MandiApplication.java` | Entry point |
| `src/main/java/com/example/mandi/service/PriceService.java` | Core pricing logic |
| `src/main/java/com/example/mandi/service/AgmarknetService.java` | data.gov.in API client |
| `src/main/java/com/example/mandi/service/MatcherService.java` | Crop/mandi name matching |
| `src/main/java/com/example/mandi/service/MandiCatalog.java` | Loads mandis + saved data |
| `src/main/java/com/example/mandi/service/StateTownCommodityService.java` | Dropdown data service |
| `src/main/java/com/example/mandi/service/PriceHistoryService.java` | Trend analysis |
| `src/main/java/com/example/mandi/service/AiService.java` | AI/LLM integration (Gemini support) |
| `src/main/java/com/example/mandi/service/HardcodedPriceService.java` | Hardcoded price data |
| `src/main/java/com/example/mandi/controller/AskController.java` | HTTP endpoints |
| `src/main/java/com/example/mandi/controller/AdvisoryController.java` | AI advisory |
| `src/main/java/com/example/mandi/config/DotenvLoader.java` | Loads `.env` file |
| `src/main/java/com/example/mandi/config/SmartPortInitializer.java` | Auto port fallback |
| `src/main/java/com/example/mandi/config/CorsConfig.java` | CORS support |
| `src/main/java/com/example/mandi/exception/GlobalExceptionHandler.java` | Error handling |
| `src/main/resources/static/index.html` | Complete UI |
| `src/main/resources/mandi-data.json` | 30+ states, districts, markets, commodities |
| `src/main/resources/mandis.json` | 17 Maharashtra mandi locations |
| `src/main/resources/saved-records.json` | Price snapshot data |
| `src/main/resources/application.properties` | All configuration |
| `src/main/resources/META-INF/spring.factories` | Bean registrations |
| `src/test/java/com/example/mandi/controller/AskControllerIntegrationTest.java` | Integration tests |

---

## 17. QUICK COMMANDS CHEAT SHEET

```powershell
# Start app (saved data mode)
./mvnw.cmd spring-boot:run

# Start app (live API mode)
$env:DATA_GOV_API_KEY="key"; $env:MANDI_USE_SAVED_DATA="false"; ./mvnw.cmd spring-boot:run

# Start app with AI (Gemini)
$env:DATA_GOV_API_KEY="key"; $env:MANDI_USE_SAVED_DATA="false"; $env:MANDI_AI_PROVIDER="gemini"; $env:MANDI_AI_API_KEY="your_key"; $env:MANDI_AI_MODEL="gemini-1.5-flash"; ./mvnw.cmd spring-boot:run

# Run tests
./mvnw.cmd test

# Build JAR
./mvnw.cmd clean package -DskipTests

# Run with Docker
docker build -t mandi-vani . && docker run -p 5000:5000 mandi-vani

# Stop app
Get-Process java | Stop-Process -Force

# Check if app is running
Invoke-WebRequest http://localhost:5000/api/states
```

---

## 18. GIT REPOSITORY

**Repository:** https://github.com/shashank0470/Mandi-Vani-AI-Powered-Mandi-Price-Voice-Assistant-for-Farmers-.git  
**Branch:** `main`  
**Files:** 39 files committed  

**To clone:**
```bash
git clone https://github.com/shashank0470/Mandi-Vani-AI-Powered-Mandi-Price-Voice-Assistant-for-Farmers-.git
```

**Note:** `.env` file is NOT committed — contains your `DATA_GOV_API_KEY` and `MANDI_AI_API_KEY`

---

## 19. CONTACT / SUPPORT

- Project: Mandi Vani — Mandi Price Voice Assistant
- Version: 1.0.0
- Location: `C:\Users\sumit.SHASHANK\Desktop\Project\Mandi\mandi-price-assistant-java`
- Documentation: `PROJECT_DOCUMENTATION.md` (this file)
- GitHub: https://github.com/shashank0470/Mandi-Vani-AI-Powered-Mandi-Price-Voice-Assistant-for-Farmers-.git

---

## 20. LICENSE

MIT. Built for farmers, by farmers.