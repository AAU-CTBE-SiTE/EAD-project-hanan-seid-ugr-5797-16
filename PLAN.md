# Plan (one stage per week, several small commits each)

**Roles:** ADMIN, USER (guest)
**Reservation states:** PENDING -> CONFIRMED -> CHECKED_IN -> CHECKED_OUT; PENDING/CONFIRMED -> CANCELLED

1. Config Server, Eureka, Gateway, Compose, CI (this stage)
2. auth-user-service: register, login, BCrypt, JWT, roles; PostgreSQL; validation and ProblemDetail
3. hotel-service: hotels, room types, rooms; pagination and filters; DTOs
4. reservation-service: availability, no double booking (@Transactional with locking), state changes, Feign with timeout/fallback
5. React (Vite, TypeScript) frontend: login, protected routes, search, book, list, detail; CORS at Gateway
6. ai-service: Spring AI + Ollama tools (findAvailableRooms, getMyReservations) forwarding the user's JWT
7. OpenTelemetry + Jaeger, aggregated Swagger UI, Postman collection
8. Unit and integration tests, DEPLOYMENT.md, README diagram and CI badge, trace screenshot, defense practice
