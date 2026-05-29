# Trusselsmodel - Private Noter

## Assets

- Brugerkonti
- Password hashes
- Login sessions
- Private noter
- MySQL database
- Security event logs

## Trust boundaries

- Browser til server over HTTP/HTTPS.
- Spring MVC/Security-lag til service-lag.
- Service-lag til database via JPA repositories.
- Servermiljø til MySQL.
- CI/DAST-miljø til kørende applikation.

## Data flow diagram

```mermaid
flowchart LR
    Browser[Brugerens browser] -->|HTTPS i production / HTTP lokalt| Spring[Spring MVC controllers]
    Spring --> Security[Spring Security filter chain]
    Security --> Services[Service-lag]
    Services --> Repos[JPA repositories]
    Repos --> DB[(MySQL database)]
    Services --> Events[SecurityEventService]
    Events --> DB
```

## STRIDE

| STRIDE | Trussel | Risiko | Foranstaltning |
| --- | --- | --- | --- |
| Spoofing | Angriber forsøger at logge ind som en anden bruger | Uautoriseret adgang til noter | BCrypt-hashed passwords, Spring Security login, rate limiting |
| Tampering | Angriber ændrer note-id i URL for at redigere andre noter | IDOR og datamanipulation | `NoteService` henter altid note med både note-id og bruger-id |
| Repudiation | Bruger eller angriber benægter loginforsøg eller notehandlinger | Manglende sporbarhed | `SecurityEvent` logger login, access denied og note create/update/delete |
| Information disclosure | Andre brugeres noter vises via direkte URL | Databrud | Server-side authorization i service-laget og 404 ved fremmede note-id'er |
| Denial of service | Mange loginforsøg belaster loginflowet | Brute-force og støj | In-memory begrænsning pr. email og IP |
| Elevation of privilege | Ikke-logget bruger prøver note-endpoints | Adgang uden session | Spring Security kræver authentication for `/notes/**` |

## Behandlede trusler

### Uautoriseret adgang til andre brugeres noter og IDOR

Alle noteoperationer går gennem `NoteService`. Repositoriet bruger `findByIdAndOwnerId`, så en note kun kan findes, hvis id matcher den aktuelle bruger. Controlleren henter ikke noter direkte fra repository.

### Password leakage

Passwords gemmes med BCrypt i feltet `password_hash`. Passwords logges ikke, og loginfejl gemmer kun email/IP og event type.

### Brute-force login

`LoginAttemptService` tæller fejlede loginforsøg pr. email og IP. Efter 5 fejl i vinduet blokeres login midlertidigt.

### Session hijacking

Spring Security håndterer session fixation protection. Session cookie er HttpOnly og SameSite=Lax. I production skal `SESSION_COOKIE_SECURE=true` sættes, så cookies kun sendes over HTTPS.

### CSRF

CSRF er slået til i Spring Security. Alle POST-formularer i Thymeleaf inkluderer `_csrf` token.

### XSS

Brugerinput vises med `th:text`, som escaper HTML. Noteindhold vises med CSS `white-space: pre-wrap`, ikke med `th:utext`.

### SQL injection

Dataadgang sker gennem Spring Data JPA repositories. Der er ingen string concatenation i SQL-queries.

### Følsomme data i logs

Security logs indeholder event type, email, userId og IP. Passwords og noteindhold logges ikke.

### Manglende HTTPS i deployment

Lokalt kører appen typisk over HTTP. I deployment skal appen køre bag HTTPS, og `SESSION_COOKIE_SECURE=true` skal være sat.

## Residual risks

- Noteindhold er ikke krypteret i databasen. Hvis databasen kompromitteres, afhænger beskyttelsen af databaseadgang, backup-sikkerhed og driftssikkerhed.
- In-memory rate limiting virker kun pr. applikationsinstans og nulstilles ved genstart.
- Der er ikke implementeret email-verifikation eller password reset.