# ⚡ API Rate Limiter & Gateway

A production-grade API Rate Limiter and Gateway service with real-time analytics dashboard. Built with **Spring Boot**, **Redis**, **MySQL**, and **React**.

![Java](https://img.shields.io/badge/Java-17-orange?style=flat-square)
![Spring Boot](https://img.shields.io/badge/Spring%20Boot-3.2-green?style=flat-square)
![Redis](https://img.shields.io/badge/Redis-7-red?style=flat-square)
![MySQL](https://img.shields.io/badge/MySQL-8-blue?style=flat-square)
![React](https://img.shields.io/badge/React-18-61DAFB?style=flat-square)

---

## What This Does

Every API request passes through this gateway. It validates the API key, checks rate limits using Redis atomic operations, logs the request, and forwards it to the backend — all in under 30ms. If a client exceeds their rate limit, they get blocked with a `429 Too Many Requests` response.

Think of it as a lightweight version of **Kong** or **AWS API Gateway**.

## Architecture

```
Client Request
      │
      ▼
┌──────────────────────────────────────────┐
│              API Gateway                  │
│                                          │
│  1. IP Blacklist/Whitelist Check (Redis)  │
│  2. API Key Validation (MySQL)           │
│  3. Rate Limit Check (Redis Lua Script)  │
│  4. Forward to Backend                   │
│  5. Log Request (Async)                  │
│  6. Return Response + Rate Limit Headers │
└──────────────────────────────────────────┘
      │                    │
      ▼                    ▼
┌──────────┐        ┌──────────┐
│  Redis   │        │  MySQL   │
│          │        │          │
│ • Rate   │        │ • API    │
│   limits │        │   Keys   │
│ • IP     │        │ • Logs   │
│   cache  │        │ • Plans  │
│ • Lua    │        │ • Alerts │
│   scripts│        │          │
└──────────┘        └──────────┘
```

## Features

### Rate Limiting (3 Algorithms)
- **Token Bucket** — Smooth rate limiting with burst tolerance. Tokens refill continuously.
- **Sliding Window Counter** — Precise counting over a rolling time window using Redis sorted sets.
- **Fixed Window Counter** — Lightweight counter that resets at window boundaries.

All algorithms use **Redis Lua scripts** for atomic execution — no race conditions even under 1000+ concurrent requests.

### API Gateway
- Reverse proxy that forwards requests to backend services
- API key validation with plan-based rate limits
- Endpoint scoping — restrict keys to specific routes
- Response headers: `X-RateLimit-Limit`, `X-RateLimit-Remaining`, `Retry-After`

### IP Management
- Manual IP whitelist (bypass rate limiting) and blacklist (block completely)
- **Auto-blacklist** — IPs that exceed rate limits 5+ times in 10 minutes are automatically blocked for 1 hour
- Redis-cached lookups for sub-millisecond IP checks

### Analytics & Monitoring
- Real-time dashboard with request counts, error rates, avg latency
- Top API consumers and top IP addresses
- Status code distribution
- Paginated, searchable request logs

### Alerting (Automated)
- High error rate detection (>10% in 5-min window)
- DDoS detection (500+ requests/min from single IP)
- Rate limit usage warnings at 80% threshold

### Security
- JWT authentication for admin dashboard
- BCrypt password hashing
- CORS configuration
- API key generation with UUID

## Tech Stack

| Layer | Technology |
|-------|-----------|
| Backend | Java 17, Spring Boot 3.2, Spring Security, Spring Data JPA |
| Database | MySQL 8.0 |
| Cache | Redis 7 (with Lua scripting) |
| Auth | JWT (jjwt), BCrypt |
| Frontend | React 18, Tailwind CSS, Recharts, React Router |
| Build | Maven, Vite |
| Infrastructure | Docker Compose |

## Screenshots

### Login
![Login](screenshots/login.png)

### Dashboard
![Dashboard](screenshots/dashboard-data.png)

### API Keys Management
![API Keys](screenshots/api-keys.png)

### Rate Limit Tester
![Rate Limit Test](screenshots/rate-limit-test.png)

### Request Logs
![Request Logs](screenshots/request-logs.png)
## Getting Started

### Prerequisites
- Java 17 ([Download](https://adoptium.net/))
- Maven ([Download](https://maven.apache.org/download.cgi))
- Docker Desktop ([Download](https://www.docker.com/products/docker-desktop/))
- Node.js 18+ ([Download](https://nodejs.org/))

### Setup

```bash
# 1. Clone the repo
git clone https://github.com/RiteshReddy05/api-rate-limiter.git
cd api-rate-limiter

# 2. Start MySQL and Redis
docker-compose up -d

# 3. Start the backend (new terminal)
cd backend
mvn spring-boot:run

# 4. Start the frontend (new terminal)
cd frontend
npm install
npm run dev

# 5. Open browser
open http://localhost:5173
```

### Default Login
| Username | Password | Role |
|----------|----------|------|
| admin | admin123 | SUPER_ADMIN |

### Default Rate Limit Plans
| Plan | Requests/Min | Requests/Hour | Algorithm |
|------|-------------|---------------|-----------|
| FREE | 10 | 100 | Sliding Window |
| PRO | 100 | 10,000 | Sliding Window |
| ENTERPRISE | 1,000 | 100,000 | Token Bucket |

## API Endpoints

### Auth
| Method | Endpoint | Description |
|--------|----------|-------------|
| POST | `/api/auth/login` | Admin login, returns JWT |
| POST | `/api/auth/register` | Register new admin |

### API Keys
| Method | Endpoint | Description |
|--------|----------|-------------|
| GET | `/api/keys` | List all API keys |
| POST | `/api/keys` | Create new API key |
| PUT | `/api/keys/:id` | Update API key |
| POST | `/api/keys/:id/revoke` | Revoke API key |
| POST | `/api/keys/:id/regenerate` | Regenerate API key |
| DELETE | `/api/keys/:id` | Delete API key |

### Gateway (Proxy)
| Method | Endpoint | Description |
|--------|----------|-------------|
| ANY | `/gateway/**` | Rate-limited proxy (requires `X-API-Key` header) |

### Analytics
| Method | Endpoint | Description |
|--------|----------|-------------|
| GET | `/api/analytics/dashboard` | Dashboard stats |
| GET | `/api/analytics/full` | Full analytics data |
| GET | `/api/analytics/top-consumers` | Top API key consumers |
| GET | `/api/analytics/logs` | Search request logs |

### IP Rules
| Method | Endpoint | Description |
|--------|----------|-------------|
| GET | `/api/ip-rules` | List all IP rules |
| POST | `/api/ip-rules` | Add whitelist/blacklist rule |
| DELETE | `/api/ip-rules/:id` | Remove IP rule |

## How Rate Limiting Works

### Why Redis Lua Scripts?

A naive approach to rate limiting:
```
count = redis.GET(key)
if count < limit:
    redis.INCR(key)
    allow()
```

This has a **race condition** — two concurrent requests could both read `count=99` when limit is 100, both pass, and now you've allowed 101 requests.

The solution: **Redis Lua scripts execute atomically** on Redis's single-threaded event loop. The entire check-and-increment happens as one operation:

```lua
local current = redis.call('incr', key)
if current == 1 then
    redis.call('expire', key, window)
end
if current <= max then
    return {1, max - current, 0}  -- allowed
else
    return {0, 0, ttl}            -- blocked
end
```

No race conditions, even with thousands of concurrent requests.

## Database Schema

6 tables: `admin_users`, `api_keys`, `rate_limit_plans`, `request_logs`, `ip_rules`, `alert_logs`

Key design decisions:
- Request logs indexed on `timestamp`, `api_key_value`, `ip_address`, `status_code` for fast analytics queries
- IP rules have composite unique key on `(ip_address, rule_type)` to prevent duplicates
- Alert logs support JSON metadata field for flexible alert context

## Project Structure

```
api-rate-limiter/
├── docker-compose.yml
├── README.md
├── backend/
│   ├── pom.xml
│   └── src/main/java/com/ratelimiter/
│       ├── config/             # Redis, Security, Async, RestTemplate
│       ├── controller/         # 9 REST controllers
│       ├── dto/                # Request/Response DTOs
│       ├── entity/             # 6 JPA entities
│       ├── exception/          # Custom exceptions + global handler
│       ├── repository/         # Spring Data JPA repositories
│       ├── security/           # JWT utils + auth filter
│       └── service/
│           ├── ratelimit/      # 3 rate limiting algorithms
│           └── *.java          # Business logic services
└── frontend/
    ├── package.json
    └── src/
        ├── components/         # Layout with sidebar
        ├── pages/              # 7 dashboard pages
        └── utils/              # Axios API client
```

## License

MIT

---

Built by Ritesh Reddy
(https://github.com/RiteshReddy05)