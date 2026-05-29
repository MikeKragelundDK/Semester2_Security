# Arkitektur — demoSikkerApp

Spring Boot + Spring Security web-app (server-side sessions, Thymeleaf) med MySQL.

## Arkitektur / request-flow

En request passerer Spring Security-filterkæden, før den når MVC-laget. De relevante
sikkerhedskontroller er fremhævet.

```mermaid
flowchart TB
    U["Bruger / browser<br/>Thymeleaf-sider · JSESSIONID-cookie<br/>(HttpOnly, SameSite=Lax)"]

    subgraph FC["Spring Security Filter Chain"]
        direction TB
        F1["LoginRateLimitFilter (custom)<br/>blokerer efter 5 fejl pr. IP/email"]
        F2["CsrfFilter<br/>synchronizer token (_csrf)"]
        F3["UsernamePasswordAuthenticationFilter<br/>form-login POST /login"]
        F4["ExceptionTranslationFilter"]
        F5["Security headers<br/>CSP · X-Frame-Options DENY · Referrer-Policy"]
        F1 --> F2 --> F3 --> F4 --> F5
    end

    subgraph WEB["Web-lag — Spring MVC controllers"]
        direction TB
        C1["HomeController"]
        C2["AuthController<br/>/register · /login"]
        C3["NoteController<br/>/notes CRUD"]
    end

    subgraph SVC["Service-lag"]
        direction TB
        S1["UserService<br/>register + BCrypt-hash (cost 13)"]
        S2["NoteService<br/>ejerskabstjek — IDOR-beskyttelse"]
        S3["SecurityEventService<br/>audit-log"]
        S4["LoginAttemptService<br/>tæller fejl pr. IP/email"]
    end

    subgraph REPO["Data-lag — Spring Data JPA"]
        direction TB
        R1["UserRepository"]
        R2["NoteRepository"]
        R3["SecurityEventRepository"]
    end

    DB[("MySQL<br/>app_users · notes · security_events")]

    AM["AuthenticationManager<br/>CustomUserDetailsService + BCryptPasswordEncoder"]
    SH["LoginSuccessHandler /<br/>LoginFailureHandler"]
    AD["ApplicationAccessDeniedHandler<br/>403-side"]

    U -->|"request + JSESSIONID"| FC
    FC --> WEB

    F3 -.-> AM
    AM -.-> R1
    F3 -.->|"success / failure"| SH
    SH -.-> S4
    SH -.-> S3
    F1 -.-> S4
    F4 -.->|"AccessDeniedException"| AD

    C1 --> S2
    C2 --> S1
    C3 --> S2
    S1 --> R1
    S2 --> R2
    S2 --> R1
    S2 --> S3
    S3 --> R3
    R1 --> DB
    R2 --> DB
    R3 --> DB
```

### Sikkerhedskontroller i flowet
- **Autentificering:** form-login → `AuthenticationManager` → `CustomUserDetailsService` +
  BCrypt (cost 13). Identitet bæres af en opaque `JSESSIONID` (server-side session).
- **Brute force:** `LoginRateLimitFilter` blokerer efter 5 fejl pr. IP/email.
- **CSRF:** synchronizer-token på alle state-changing POST'er.
- **Autorisation / IDOR:** `NoteService` slår altid noter op via `findByIdAndOwnerId` —
  en fremmed note giver `404` (ikke `403`), så eksistens ikke lækkes.
- **Audit:** `SecurityEventService` logger login/CRUD/adgang-nægtet til `security_events`.
- **Hærdning:** CSP, `X-Frame-Options: DENY`, Referrer-Policy; HttpOnly/SameSite-cookie.

## UML-klassediagram

```mermaid
classDiagram
    direction LR

    class User {
        +Long id
        +String email
        +String passwordHash
        +Instant createdAt
        +Instant updatedAt
    }
    class Note {
        +Long id
        +String title
        +String content
        +Instant createdAt
        +Instant updatedAt
    }
    class SecurityEvent {
        +Long id
        +String eventType
        +String email
        +Long userId
        +String ipAddress
        +Instant createdAt
    }
    Note "*" --> "1" User : owner

    class NoteController {
        +list()
        +newForm()
        +create()
        +show()
        +editForm()
        +update()
        +delete()
    }
    class AuthController {
        +registerForm()
        +register()
        +login()
    }

    class NoteService {
        +findAllForCurrentUser(userId)
        +findByIdForCurrentUser(noteId, userId)
        +createForCurrentUser(...)
        +updateForCurrentUser(...)
        +deleteForCurrentUser(...)
    }
    class UserService {
        +register(RegisterForm) User
        +normalizeEmail(email)
    }
    class SecurityEventService {
        +record(type, email, userId, ip)
    }
    class LoginAttemptService {
        +isBlocked(email, ip) boolean
        +recordFailure(email, ip)
        +recordSuccess(email, ip)
    }

    class CustomUserDetails {
        +Long id
        +String email
        +getAuthorities()
    }
    class CustomUserDetailsService {
        +loadUserByUsername(email) UserDetails
    }
    class LoginRateLimitFilter
    class LoginSuccessHandler
    class LoginFailureHandler
    class ApplicationAccessDeniedHandler
    class SecurityConfig

    class UserDetails {
        <<interface>>
    }
    class UserDetailsService {
        <<interface>>
    }
    class UserRepository {
        <<interface>>
        +findByEmailIgnoreCase(email)
        +existsByEmailIgnoreCase(email)
    }
    class NoteRepository {
        <<interface>>
        +findAllByOwnerIdOrderByUpdatedAtDesc(ownerId)
        +findByIdAndOwnerId(id, ownerId)
    }
    class SecurityEventRepository {
        <<interface>>
    }

    UserDetails <|.. CustomUserDetails
    UserDetailsService <|.. CustomUserDetailsService
    CustomUserDetails ..> User : wraps

    NoteController --> NoteService
    AuthController --> UserService
    NoteService --> NoteRepository
    NoteService --> UserRepository
    NoteService --> SecurityEventService
    UserService --> UserRepository
    SecurityEventService --> SecurityEventRepository
    CustomUserDetailsService --> UserRepository
    LoginRateLimitFilter --> LoginAttemptService
    LoginRateLimitFilter --> SecurityEventService
    LoginSuccessHandler --> LoginAttemptService
    LoginSuccessHandler --> SecurityEventService
    LoginFailureHandler --> LoginAttemptService
    LoginFailureHandler --> SecurityEventService

    NoteRepository ..> Note
    UserRepository ..> User
    SecurityEventRepository ..> SecurityEvent
```
