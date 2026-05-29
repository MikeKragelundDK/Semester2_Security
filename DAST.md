# DAST med OWASP ZAP

---

## Forudsætninger

- Docker Desktop er installeret og kører
- MySQL kører med de datasource-værdier, appen bruger
- Du står i projektmappen i PowerShell

---

## Trin 1: Start appen med DAST-profil

DAST-scanningen køres mod appen med Spring-profilen `scan` på port `8081`.

```powershell
.\mvnw.cmd spring-boot:run "-Dspring-boot.run.profiles=scan" "-Dspring-boot.run.arguments=--server.port=8081"
```

`scan`-profilen bruges kun til DAST. Den gør det muligt for ZAP at sende POST-requests i scanningen uden at blive stoppet af CSRF-håndhævelse eller login rate limiting. Den er ikke produktionsprofilen.

---

## Trin 2: Kør full scan

Åbn et **nyt** PowerShell-vindue i samme projektmappe.

> Vigtigt på Windows: inde fra Docker-containeren er `localhost` ikke din maskine.
> Brug `host.docker.internal` for at ramme appen.

Kør OWASP ZAP full scan:

```powershell
docker run --rm -t -v "${PWD}:/zap/wrk" ghcr.io/zaproxy/zaproxy:stable zap-full-scan.py -d -m 1 -T 5 -t http://host.docker.internal:8081 -n dast/demoSikkerApp.context -U zap-dast-user -r dast/zap-report.html -I -z "-config scanner.maxScanDurationInMins=5 -config scanner.maxRuleDurationInMins=1"
```

Kommandoen gør følgende:

- bruger target `http://host.docker.internal:8081`
- loader ZAP-contexten `dast/demoSikkerApp.context`
- scanner som brugeren `zap-dast-user`
- viser debug/progress-output med `-d`
- kører ZAP spider
- kører passive scan
- kører active scan
- gemmer HTML-rapporten i `dast/zap-report.html`

Tidsgrænserne er vigtige, fordi ZAP full scan ellers kan bruge meget lang tid på enkelte active scan-regler uden at applikationen nødvendigvis skriver SQL imens. Her er spideren begrænset med `-m 1`, ZAP start/passive-scan wait med `-T 5`, active scan samlet med `scanner.maxScanDurationInMins=5`, og hver active scan-regel med `scanner.maxRuleDurationInMins=1`.

`-I` betyder, at Docker-kommandoen ikke fejler bare fordi ZAP finder warnings. Warnings fremgår stadig af rapporten.

---

## Trin 3: Åbn rapporten

```powershell
start .\dast\zap-report.html
```

---

## Opsummeret

Terminal 1:

```powershell
.\mvnw.cmd spring-boot:run "-Dspring-boot.run.profiles=scan" "-Dspring-boot.run.arguments=--server.port=8081"
```

Terminal 2:

```powershell
docker run --rm -t -v "${PWD}:/zap/wrk" ghcr.io/zaproxy/zaproxy:stable zap-full-scan.py -d -m 1 -T 5 -t http://host.docker.internal:8081 -n dast/demoSikkerApp.context -U zap-dast-user -r dast/zap-report.html -I -z "-config scanner.maxScanDurationInMins=5 -config scanner.maxRuleDurationInMins=1"
start .\dast\zap-report.html
```
