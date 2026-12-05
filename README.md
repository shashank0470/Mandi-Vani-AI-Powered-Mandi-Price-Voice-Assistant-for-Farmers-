# मंडी वाणी · Mandi Vani

**AI-Powered Mandi Price Voice Assistant for Farmers** — Production-ready Java Spring Boot 3 / Java 21 application.

---

## What it does

A farmer asks (voice or text), for example:

- `"onion price Pune"` — Single crop price
- `"potato, tomato and cabbage in Pune"` — **Multi-crop batch query**
- `"onion, tomato, potato in Nashik Gujarat"` — **Multi-crop across states**
- `"should I sell onion today?"` — **AI price-trend advisory**
- `"कांदा, टमाटर और आलू का भाव पुणे में क्या है?"` — Hindi multi-crop
- `"कांदा, टोमॅटो आणि बटाट्याचे भाव पुणे मध्ये काय आहेत?"` — Marathi multi-crop

**Dropdown interface:** Select State → District → Market/Town → Vegetable from searchable dropdowns. Select multiple vegetables — they appear as chips. Works with voice, text, or dropdowns — all three methods together.

---

## What's New in This Version

| Feature | Description |
|---------|-------------|
| 🗺️ **Multi-State Support** | Query prices from any Indian state (30+ states supported) |
| 📋 **Cascading Dropdowns** | State → District → Market → Vegetable, all searchable |
| 🥬 **Multi-Select Vegetables** | Select multiple vegetables, they appear as removable chips |
| 🔍 **Searchable Dropdowns** | Type to filter options in any dropdown |
| 🌐 **Multi-Language Dropdowns** | Dropdown items translate to English/Hindi/Marathi |
| 🌐 **Browser-Testable API** | GET endpoints for all price queries — test directly in Chrome address bar |
| 📊 **35 Tests** | 33 original + 2 new state tests + integration tests |
| 🐛 **Bug Fixes** | Fixed API key loading, mic button stuck, placeholder HTML, saved-data default |

---

## Features

| Feature | Description |
|---|---|
| 🔍 **Single & multi-crop lookup** | Ask about 1–5 crops in one query |
| 🥬 **Multi-select vegetables** | Select multiple veggies from dropdown, they appear as chips |
| 🗣️ **Voice input & output** | Browser SpeechRecognition + SpeechSynthesis |
| 🌐 **3 languages** | English, हिन्दी, मराठी |
| 📊 **Price trends** | Up / down / stable vs last observation |
| 🤖 **AI advisory** | "Sell now or wait?" via optional LLM |
| ⚡ **Resilient API** | Timeouts, retries, pagination, cache fallback |
| 🛡️ **Production-ready** | Validation, global error handler, Actuator health, tests |
| 📱 **Mobile-first UI** | Professional, responsive, farmer-friendly |
| 🐳 **Docker-ready** | Multi-stage build, non-root user, healthcheck |

---

## Data

- **Source**: Agmarknet daily mandi prices, data.gov.in, resource `9ef84268-d588-465a-a308-a864a43d0070`.
- **Default**: Uses a saved snapshot (`src/main/resources/saved-records.json`) so the app works immediately without an API key.
- **Live mode**: Set `MANDI_USE_SAVED_DATA=false` and provide `DATA_GOV_API_KEY` to query the live Agmarknet API.
- **Multi-state**: `mandi-data.json` contains 30+ Indian states with districts, markets, and commodities.
- Prices are per quintal. Every price comes from Agmarknet records — nothing is invented.
- Sweet Potato records are excluded from Potato answers (exact crop-name filter).

---

## Quick Start

### Option 1: Run locally (saved data, no API key needed)

```powershell
# Requires Java 21 and Maven
cd C:\Users\sumit.SHASHANK\Desktop\Project\Mandi\mandi-price-assistant-java
./mvnw spring-boot:run
# Open http://localhost:5000
```

### Option 2: Live Agmarknet API (API key required)

```powershell
export DATA_GOV_API_KEY=your_data_gov_key_here
export MANDI_USE_SAVED_DATA=false
./mvnw spring-boot:run
```

### Option 3: Docker

```bash
# Build
docker build -t mandi-vani .

# Run (saved data mode)
docker run -p 5000:5000 mandi-vani

# Run with live API + AI
docker run -p 5000:5000 \
  -e DATA_GOV_API_KEY=your_key \
  -e MANDI_USE_SAVED_DATA=false \
  -e MANDI_AI_PROVIDER=openai \
  -e MANDI_AI_API_KEY=your_ai_key \
  mandi-vani
```

Or with Compose:

```bash
docker-compose up
```

---

## Configuration (`application.properties` or env vars)

| Property | Env var | Default | Description |
|---|---|---|---|
| `DATA_GOV_API_KEY` | `DATA_GOV_API_KEY` | *(required for live API)* | data.gov.in API key |
| `mandi.use-saved-data` | `MANDI_USE_SAVED_DATA` | `false` | Use saved snapshot vs live API |
| `mandi.api.state` | `MANDI_API_STATE` | `Maharashtra` | Default state |
| `mandi.api.cache-seconds` | `MANDI_CACHE_SECONDS` | `21600` (6h) | Live API cache TTL |
| `mandi.api.connect-timeout-seconds` | `MANDI_CONNECT_TIMEOUT` | `10` | API connect timeout |
| `mandi.api.read-timeout-seconds` | `MANDI_READ_TIMEOUT` | `15` | API read timeout |
| `mandi.api.max-retries` | `MANDI_MAX_RETRIES` | `3` | Retries on transient failure |
| `mandi.api.page-size` | `MANDI_PAGE_SIZE` | `1000` | Records per API page |
| `mandi.ai.provider` | `MANDI_AI_PROVIDER` | `none` | `openai`, `gemini`, `groq`, or `none` |
| `mandi.ai.api-key` | `MANDI_AI_API_KEY` | — | LLM API key |
| `mandi.ai.model` | `MANDI_AI_MODEL` | `gpt-3.5-turbo` | LLM model |
| `mandi.app.default-base` | `MANDI_DEFAULT_BASE` | `Pune` | Default base town |
| `mandi.app.default-max-km` | `MANDI_DEFAULT_MAX_KM` | `50` | Default max distance |
| `mandi.app.max-crops-per-query` | `MANDI_MAX_CROPS_PER_QUERY` | `5` | Max crops per batch query |
| `server.port` | `PORT` | `5000` | HTTP port |

⚠️ **Never hardcode `DATA_GOV_API_KEY`**. Always inject via environment variable or `.env` file.

---

## API Endpoints

### Price Query

| Endpoint | Method | Description |
|----------|--------|-------------|
| `GET /api/ask?text=...&lang=...&base=...&max_km=...&state=...` | GET | Single crop price query (browser-testable) |
| `POST /api/ask` | POST | `{text, lang, base, max_km, state}` Single-crop price query |
| `GET /api/ask-multi?text=...&lang=...&base=...&max_km=...&state=...` | GET | Multi-crop batch query (browser-testable) |
| `POST /api/ask-multi` | POST | `{text, lang, base, max_km, state}` Multi-crop batch query (1–5 crops) |

### Dropdown Data (NEW)

| Endpoint | Method | Description |
|----------|--------|-------------|
| `GET /api/states` | GET | List all states |
| `GET /api/districts/{state}` | GET | Districts for a state |
| `GET /api/markets/{state}/{district}` | GET | Markets (towns) for a state+district |
| `GET /api/commodities/{state}` | GET | Commodities (vegetables) for a state |
| `GET /api/translate/state/{state}?lang=en\|hi\|mr` | GET | Translated state name |
| `GET /api/translate/commodity/{commodity}?lang=en\|hi\|mr` | GET | Translated commodity name |

### Other Endpoints

| Endpoint | Method | Description |
|----------|--------|-------------|
| `GET /api/mandis` | GET | List of mandi names |
| `GET /api/crops` | GET | Crops with available data |
| `GET /api/examples` | GET | Example farmer questions by language |
| `POST /api/advisory` | POST | AI crop advisory |
| `GET /api/ai/status` | GET | AI provider status |
| `GET /actuator/health` | GET | Application health |

---

## Testing

```powershell
./mvnw test
```

**35 tests pass** covering: crop/mandi matching (EN/HI/MR), multi-crop detection, market resolution, price trend computation, Sweet Potato exclusion, multi-state API, cache filename includes state, and all API endpoints.

---

## Production Checklist

- [x] No hardcoded secrets (API key via env var / .env)
- [x] Input validation (`@Valid`, field constraints)
- [x] Global exception handler (consistent JSON errors)
- [x] Structured logging (SLF4J/Logback)
- [x] RestClient timeouts + retries + cache fallback
- [x] Paginated Agmarknet API calls
- [x] Actuator `/health`, `/info`, `/metrics`
- [x] Docker multi-stage build, non-root user
- [x] CORS support
- [x] CI pipeline (GitHub Actions)
- [x] Mobile-first responsive UI
- [x] Unit tests (35 tests passing)
- [x] Multi-state support
- [x] Multi-select vegetable dropdown
- [x] Searchable dropdowns

---

## Roadmap

- [ ] PostgreSQL price history (replace in-memory)
- [ ] Scheduled daily Agmarknet snapshot job
- [ ] SMS/USSD gateway for basic phones
- [ ] Price forecast model (Python microservice)
- [ ] Push notifications for price alerts
- [ ] More Indian languages (Gujarati, Punjabi, Telugu, Tamil)

---

## Documentation

Complete project documentation is in `PROJECT_DOCUMENTATION.md` — includes all bug fixes, features, architecture, API endpoints, configuration, testing, and future roadmap.

---

## License

MIT. Built for farmers, by farmers.
