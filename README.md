# Private Noter - sikker Spring Boot noteapp

## Problemformulering

"Hvordan kan en webapplikation til private noter designes og implementeres med fokus på beskyttelse af brugerdata gennem trusselsmodellering, adgangskontrol, sikker håndtering af loginoplysninger og dynamisk applikationssikkerhedstest?"

## Kort beskrivelse

Private Noter er en server-side rendered webapplikation, hvor brugere kan oprette en konto, logge ind og administrere egne private noter. Applikationen demonstrerer adgangskontrol, CSRF-beskyttelse, server-side sessions, password hashing, inputvalidering, sikker noteadgang mod IDOR og logging af sikkerhedshændelser.

## Tech stack

- Java 21
- Spring Boot 4
- Spring MVC med Thymeleaf
- Spring Security
- Spring Data JPA
- MySQL
- Jakarta Bean Validation
- BCryptPasswordEncoder
- JUnit 5, MockMvc og Spring Security Test
- OWASP ZAP full scan til DAST

## Database

Projektet bruger MySQL direkte.

Standardkonfigurationen er:

```properties
spring.datasource.url=jdbc:mysql://localhost:3306/secdemo?createDatabaseIfNotExist=true&useUnicode=true&characterEncoding=utf8&serverTimezone=UTC
spring.datasource.username=springstudent
spring.datasource.password=springstudent
```

Konfigurationen kan overskrives med environment variables:

```powershell
$env:SPRING_DATASOURCE_URL="jdbc:mysql://localhost:3306/secdemo?createDatabaseIfNotExist=true&useUnicode=true&characterEncoding=utf8&serverTimezone=UTC"
$env:SPRING_DATASOURCE_USERNAME="springstudent"
$env:SPRING_DATASOURCE_PASSWORD="springstudent"
```

## Installation

Forudsætninger:

- Java 21
- MySQL 8 eller kompatibel MySQL-server
- Maven wrapperen i projektet, dvs. `mvnw.cmd` på Windows eller `./mvnw` på macOS/Linux
- Docker, hvis OWASP ZAP full scan skal køres

Lokal opsætning:

1. Start MySQL.
2. Sørg for at brugeren `springstudent` med password `springstudent` kan oprette/bruge databasen `secdemo`, eller sæt datasource environment variables som vist ovenfor.
3. Kør appen med Maven wrapperen.

## Kør projektet lokalt

På Windows:

```powershell
.\mvnw.cmd spring-boot:run
```

På macOS/Linux:

```bash
./mvnw spring-boot:run
```

Åbn derefter:

```text
http://localhost:8080
```

## Kør tests

Tests bruger MySQL-databasen fra `application.properties`. De opretter og sletter kun testdata med emails der starter med `security-test-`.

```powershell
.\mvnw.cmd test
```

## Build

```powershell
.\mvnw.cmd package
```

## DAST med OWASP ZAP

DAST-flowet er beskrevet i [DAST.md](DAST.md).

Kort version på Windows:

```powershell
.\mvnw.cmd spring-boot:run "-Dspring-boot.run.profiles=scan" "-Dspring-boot.run.arguments=--server.port=8081"
```

Kør derefter i et nyt PowerShell-vindue:

```powershell
docker run --rm -t -v "${PWD}:/zap/wrk" ghcr.io/zaproxy/zaproxy:stable zap-full-scan.py -d -m 1 -T 5 -t http://host.docker.internal:8081 -n dast/demoSikkerApp.context -U zap-dast-user -r dast/zap-report.html -I -z "-config scanner.maxScanDurationInMins=5 -config scanner.maxRuleDurationInMins=1"
```

Kommandoen bruger ZAP-contexten i `dast/demoSikkerApp.context`, scanner som `zap-dast-user` og har tidsgrænser på spider, passive scan wait og active scan, så scanningen ikke hænger længe på enkelte regler.
