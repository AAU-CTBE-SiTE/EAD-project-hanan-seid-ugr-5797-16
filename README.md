# Hotel Reservation Management System

```
Frontend -> API Gateway -> auth-user / hotel / reservation / ai services -> one PostgreSQL each
              Eureka, Config Server (GitHub), Jaeger, Ollama
```
Stage 1 contains Config Server, Eureka and the Gateway.

## Quick start
1. Push the config repository first.
2. `cp .env.example .env` and fill in the values.
3. `docker compose up --build`
4. Check http://localhost:8080/actuator/health

See PLAN.md for the remaining stages.
