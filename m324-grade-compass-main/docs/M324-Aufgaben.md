# M324 – Tools zur Automation

## 1 Make

Die fünf Make-Aufgaben sind im lokalen Ordner `m324` gelöst. Die Datei `Make-Dokumentation.md` beschreibt die Targets für IP, Hostname und Adresse, das `.PHONY`-Target `version`, die C++-Kompilierung, den Docker-Build und das Ausblenden der Befehlszeilen. [Kursaufgaben zu Make](https://infmod.gitlab.io/m324/automation/task/index.html#1-make)

## 2 Software-Tests

Der Ausgangsstand `c9c17f9` enthielt 49 Tests. Der Lauf mit `mvn test` war vollständig erfolgreich. Nach den Ergänzungen bestanden **71 Tests**, darunter zwei PostgreSQL-Tests. `make test` führt die Backend-Tests und JaCoCo aus. `make clean` wurde geprüft und entfernte `backend/target`. [Kursaufgaben zu Software-Tests](https://infmod.gitlab.io/m324/automation/task/index.html#2-software-tests)

| Testart | Testklassen | Erkennbar am Code |
|---|---|---|
| Unit-Test | `CreateSubjectRequestTest`, `SubjectServiceTest`, `GradeServiceTest`, `AdminConfigTest` | Direkte Aufrufe ohne Spring-Kontext. Die Service-Tests ersetzen das Repository mit Mockito. |
| Controller-Test | `SubjectControllerTest`, `GradeControllerTest` | `@WebMvcTest`, HTTP-Anfragen mit MockMvc und ein gemockter Service über `@MockitoBean`. |
| Repository-Test | `SubjectRepositoryTest`, `SubjectPostgresTest` | `@DataJpaTest` lädt JPA und prüft echte Datenbankoperationen. Der Zusatztest nutzt PostgreSQL 18 via Testcontainers. |
| Integrationstest | `GradeCompassApplicationTests`, `SubjectIntegrationTest`, `GradeIntegrationTest` | `@SpringBootTest` lädt den Anwendungskontext. Die beiden API-Tests gehen per MockMvc durch Controller, Service und Repository bis zu H2. |

### JaCoCo

| Package | Line Coverage vorher | Branch Coverage vorher | Line Coverage nachher | Branch Coverage nachher |
|---|---:|---:|---:|---:|
| `subject` | 91,9 % (34/37) | 100 % (6/6) | 100 % (37/37) | 100 % (6/6) |
| `grade` | 89,5 % (34/38) | 83,3 % (5/6) | 93,1 % (27/29) | 100 % (4/4) |

Im Ausgangslauf waren unter anderem `SubjectController.update`, `SubjectController.delete`, `GradeController.create`, `GradeController.list` und `Grade.setValue` ungetestet. Die HTML- und XML-Berichte entstehen unter `backend/target/site/jacoco/`.

### Service-, Controller- und Integrationstests

- Die fünf Unit-Tests für Update und Delete im `SubjectService` waren bereits vorhanden. Sie prüfen das Kürzen von Leerzeichen, den Konflikt bei doppeltem Namen, fehlende IDs und das erfolgreiche Löschen.
- Die Notentests prüfen die Grenzwerte 1,0 und 6,0 sowie die ungültigen Werte 0,99, 6,01 und `NaN`. Zwei neue Tests schlugen am Ausgangsstand fehl. Der leere `catch` verschluckte die Datenbankexception. Zudem wurde 4,015 mit binärer Gleitkommaarithmetik auf 4,01 gerundet. Der Service gibt die ursprüngliche Exception jetzt weiter und verwendet `BigDecimal` mit `HALF_UP`.
- Die Controller-Tests prüfen die geforderten Statuscodes und JSON-Daten. Fehlende Felder bei Noten sowie leere, fehlende oder nur aus Leerzeichen bestehende Fachnamen werden jeweils parametrisiert geprüft.
- Die H2-Integrationstests prüfen Anlegen und Auflisten, den HTTP-Status 400 für eine Note von 7 und die gespeicherte Rundung. Eine unbekannte Fach-ID ergibt derzeit HTTP 201, und die Note wird gespeichert. Der Test hält dieses Verhalten fest. Fachlich ist es problematisch, weil eine Note ohne zugehöriges Fach entsteht. Eine Existenzprüfung mit passendem HTTP-Fehler und ein Fremdschlüssel wären mögliche Korrekturen.

### Laufzeit und PostgreSQL

Im Ausgangslauf war `GradeCompassApplicationTests` mit 29,8 Sekunden die langsamste Klasse. Sie startete als erste einen vollständigen Spring-Kontext mit Hibernate und Datenbank. Im Schlusslauf brauchte `GradeControllerTest` am längsten (27,5 Sekunden). Die Klasse initialisierte als erster Controller-Test Spring MVC und Mockito. `GradeIntegrationTest` startete anschliessend den ersten vollständigen Kontext (25,6 Sekunden). Reihenfolge und gemeinsam genutzte Kontexte beeinflussen die Zeiten. Für reine Validierung oder Service-Logik genügen Unit-Tests. Die beiden API-Integrationstests nutzen dieselbe Spring-Konfiguration und teilen sich den Kontext.

`SubjectPostgresTest` prüft das Speichern und erneute Laden eines Fachs sowie den Unique Constraint für den Namen. Im Schlusslauf brauchte der PostgreSQL-Repository-Test 9,1 Sekunden, der H2-Repository-Test 2,8 Sekunden. PostgreSQL braucht mehr Zeit für den Start von Container und Datenbankserver. Der Zusatztest lohnt sich für Dialekt, SQL und Constraints, die sich in H2 anders verhalten können. Spring beendet zuerst Hibernate und den Verbindungspool und stoppt dann den Testcontainer. [Spring Boot zur Lebensdauer von Testcontainern](https://docs.spring.io/spring-boot/reference/testing/testcontainers.html)

## 3 Linting mit SonarQube

Die Analyse lief in einer separaten lokalen Instanz von SonarQube Community 26.11. `make linting` erstellt den JaCoCo-Bericht, sammelt die Java-Bibliotheken und startet den Scanner. Der Token kommt aus `SONAR_TOKEN`. [Kursaufgaben zu Linting](https://infmod.gitlab.io/m324/automation/task/index.html#3-linting)

| Profil und Stand | Backend-Befunde | Frontend-Befunde | Coverage |
|---|---:|---:|---:|
| Sonar way core, Ausgangsstand | 0 | 2 Code Smells | 89,7 % |
| Sonar way comprehensive, Ausgangsstand | 19 Code Smells | 7 Code Smells | 89,7 % |
| Sonar way comprehensive, Schlusslauf | 0 | 7 Code Smells | 95,9 % |

Das Standardprofil meldete 0 Bugs und 0 Vulnerabilities. Die zwei Code Smells lagen bei den regulären Ausdrücken in `frontend/src/app/grades/grade.service.ts:15` und `frontend/src/app/subjects/subject.service.ts:10` (Regel `typescript:S8786`). Für den Vergleich wurde *Sonar way comprehensive* Java, TypeScript, CSS und Web zugewiesen. Der Schlusslauf endete mit Quality Gate **OK** und 0 Bugs, 0 Vulnerabilities sowie 0 Security Hotspots.

### Korrekturen im Backend

| Stelle | Entscheidung und Grund |
|---|---|
| `GradeService` | Ungenutzten Import, ungenutztes Feld, ungenutzte Variable, Debug-Ausgabe und auskommentierten Code entfernt. Die Repository-Referenz ist final. Der leere `catch` wurde entfernt, damit Datenbankfehler beim Aufrufer ankommen. |
| `GradeController` | Ungenutzten Import entfernt und die Referenz auf den Service als final markiert. |
| `Grade`, `Subject` | Java-Felder auf Kleinbuchstaben am Namensanfang umbenannt. Die Datenbankspalten bleiben unter ihren bisherigen Namen verfügbar. Die TODO-Kommentare für Datum und Gewicht waren keine implementierte Funktion. |
| `SubjectRepositoryTest` | Die Testobjekte werden vor der Exception-Prüfung angelegt. Das Lambda enthält nur noch den Repository-Aufruf, dessen Fehler erwartet wird. |

Der leere `catch` in `GradeService.create` ist derselbe Befund, den der Test mit einem absichtlich fehlschlagenden Repository reproduzierte.

### Wann Tests und Analyse etwas finden

Der Rundungstest zeigt, dass eine echte Eingabe von 4,015 vor der Korrektur zu 4,01 führte. SonarQube findet zum Beispiel den ungenutzten `IOException`-Import, der die erfolgreichen API-Tests nicht beeinflusste. Tests vergleichen das beobachtete Verhalten mit der Anforderung. Die statische Analyse findet zusätzlich Stellen, die Wartung oder Sicherheit erschweren.

### Zugangsdaten und Quality Gate

Die absichtlich fehlerhafte Übungsklasse wurde in einem separaten SonarQube-Projekt analysiert. `java:S2068` meldete zwei Vulnerabilities in `AdminConfig`, bei der Konstante und beim Vergleich. Das Quality Gate war bei dieser Erstanalyse **OK**. Der Bericht enthielt noch keine Bedingungen für neuen Code. Im Notenkompass kann der Wert von aussen über `APP_ADMIN_PASSWORD` gesetzt werden. Bei leerer Konfiguration weist `AdminConfig` die Anmeldung ab.

### HTML-Regel

Das separate Projekt `Sonar-HTML` prüft `Web:ImgWithoutAltCheck` mit *Sonar way extended*. Ohne `alt` meldete SonarQube eine Stelle in `index.html`, und das Quality Gate schlug fehl. Das dekorative Bild erhielt ein leeres `alt=""`. Danach meldete die Analyse null Befunde, und das Quality Gate war OK.

### Javadoc

Das Java-Profil **M324 Javadoc** erweitert *Sonar way core* um `java:S1176`. Mit der Voreinstellung `forClasses=**.api.**` meldete der Scan keinen Befund. Der Service liegt im Paket `subject`. Das Muster `**.subject.SubjectService` führte zu sechs Befunden für die Klasse, den Konstruktor und die vier öffentlichen Methoden. Die Javadoc beschreibt jetzt die Parameter, Rückgaben und fachlichen Fehlerfälle. Der erneute Scan meldete **0 Befunde**. `M324-Javadoc.xml` enthält die aktiven Regeln und die geprüften Parameter des Profils.

## 4 Abhängigkeiten

### 4.1 Abhängigkeiten verstehen

1. Fehlende oder inkompatible Bibliotheken können den Build abbrechen. Zur Laufzeit kann die Anwendung beim Start oder beim Aufruf einer Funktion scheitern, zum Beispiel weil eine Java-Klasse fehlt.
2. Die `backend/pom.xml` deklariert **11 direkte Abhängigkeiten**. `mvn -f backend/pom.xml dependency:tree` zeigt **132 Bibliotheken** inklusive der direkten Abhängigkeiten und ohne das Projekt an der Wurzel.
3. Der Parent `spring-boot-starter-parent` in Version `4.1.2` übernimmt die abgestimmten Bibliotheksversionen aus `spring-boot-dependencies`. Deshalb können die einzelnen Dependencies ihre Version meistens weglassen.
4. `runtime` stellt eine Bibliothek beim Ausführen und Testen bereit. Die Anwendung braucht den PostgreSQL-Treiber beim Datenbankzugriff. `test` beschränkt die Bibliothek auf die Tests. H2 dient dort als In-Memory-Datenbank.
5. Das Frontend hat **10 `dependencies`** für Anwendungscode und **11 `devDependencies`** für Werkzeuge wie Angular CLI, ESLint und Vitest. `package-lock.json` speichert die aufgelösten Paketversionen samt indirekten Abhängigkeiten. `npm install` kann die Lockdatei aktualisieren. `npm ci` installiert aus der Lockdatei und bricht bei Abweichungen zur `package.json` ab.

[Maven-Dokumentation](https://maven.apache.org/guides/introduction/introduction-to-dependency-mechanism.html) · [npm-Dokumentation](https://docs.npmjs.com/cli/v11/commands/npm-ci/)

### 4.2 Backend als Container

`backend/Dockerfile` baut das JAR mit Maven und JDK 25. Ins fertige Image kommen das JAR und die Java-Laufzeit. `backend/.dockerignore` schliesst das lokale `target` aus. `docker images` zeigte **1,15 GB** für die Build-Stufe und **599 MB** für das fertige Backend-Image. [Docker-Dokumentation zu Multi-Stage Builds](https://docs.docker.com/build/building/multi-stage/)

Die Befehle laufen im Projektverzeichnis. Die erste Zeile zur Datenbank ist nötig, falls Port 5432 am Rechner belegt ist.

```powershell
make docker
$env:POSTGRES_PORT = '5433'
docker compose -f backend/compose.yaml up -d
docker run -d --name notenkompass-backend --network backend_default -p 127.0.0.1:8080:8080 -e DB_URL=jdbc:postgresql://postgres:5432/gcdb grade-compass-backend:latest
```

Sobald das Backend gestartet ist, lässt sich die API abfragen. Mit der frischen Datenbank lieferte sie **HTTP 200** und `[]`.

```powershell
curl.exe -fsS http://localhost:8080/api/subjects
```

Im Compose-Netz `backend_default` ist die Datenbank unter dem Dienstnamen `postgres` auf Port 5432 erreichbar. `localhost` würde aus Sicht des Backends auf den Backend-Container selbst zeigen. [Docker-Dokumentation zu Compose-Netzwerken](https://docs.docker.com/compose/how-tos/networking/)

| Build | Dauer | Cache-Verhalten |
|---|---:|---|
| Erster Build | 73,8 s | Maven löste die Abhängigkeiten auf und baute das JAR. |
| Java-Kommentar geändert | 19,0 s | `COPY pom.xml` und `dependency:go-offline` waren im Cache. Docker kopierte den Quellcode neu und baute das JAR erneut. |
| Actuator zur `pom.xml` hinzugefügt | 68,2 s | Ab `COPY pom.xml` liefen die Build-Schritte erneut. Allein die Auflösung der Abhängigkeiten dauerte 42,4 s. |

Die beiden Änderungen für den Cache-Vergleich wurden in einer Kopie getestet. `make docker-clean` entfernte die Projektcontainer, das Netzwerk und das Backend-Image. Das Datenbank-Volume blieb erhalten. Auch der zweite Aufruf von `make docker-clean` war erfolgreich. `make test` meldete **71 bestandene Tests**.

### 4.3 Versionen nebeneinander betreiben

Das Image `grade-compass-backend:1.0` wurde mit der 100-Zeichen-Grenze gebaut. Für `2.0` gilt in `CreateSubjectRequest` die Grenze `@Size(max = 50)`. Der alte Test `nameWithExactly100Characters_isAccepted` schlug dadurch fehl. Die Tests prüfen jetzt 50 als gültige und 51 als ungültige Länge. Die Eingabefelder und die Fehlermeldung im Frontend zeigen ebenfalls die Grenze von 50 Zeichen.

Beide Images liefen gleichzeitig im Netz `backend-versionstest_default` und nutzten dieselbe PostgreSQL-Testdatenbank. Am Rechner war die Datenbank über Port 5433 erreichbar, weil 5432 bereits belegt war.

| Image | API-Port am Rechner | Anfrage mit 60 Zeichen an `POST /api/subjects` |
|---|---:|---|
| `grade-compass-backend:1.0` | 8080 | **201 Created**. Das Fach wurde gespeichert. |
| `grade-compass-backend:2.0` | 8081 | **400 Bad Request**. Der Name überschreitet die Grenze. |

Über `GET /api/subjects` konnte auch 2.0 das von 1.0 gespeicherte Fach lesen.

Für den Rollback stoppte `docker stop notenkompass-backend-2` die Version 2.0. Die Version 1.0 antwortete auf Port 8080 weiterhin mit HTTP 200 und lieferte das gespeicherte Fach.

Bei einer direkten Umbenennung von `name` in `titel` würden Abfragen von 1.0 auf die alte Spalte fehlschlagen. Das Starten des alten Images macht eine Datenbankmigration nicht rückgängig. Für einen parallelen Betrieb muss die Änderung in Schritten erfolgen, in denen beide Versionen auf die benötigten Spalten zugreifen können.

### 4.4 Frontend als Container

`frontend/Dockerfile` baut Angular mit Node, `npm ci` und `npm run build`. Das fertige Image enthält nginx und die erzeugten Dateien aus `dist/frontend/browser`.

Bei einem direkten Aufruf von `/subjects` oder `/grades` fragt der Browser zuerst nginx. Die Einstellung `try_files` in `frontend/nginx.conf` liefert für diese Routen die `index.html`. Anschliessend öffnet der Angular-Router die passende Seite. [Angular-Dokumentation zu direkten Routen](https://angular.dev/tools/cli/deployment#routed-apps-must-fall-back-to-indexhtml)

Im Projektverzeichnis das Image bauen und den Container starten.

```powershell
make docker-frontend
docker run -d --rm --name notenkompass-frontend -p 127.0.0.1:4200:80 grade-compass-frontend:latest
```

Das Frontend ist unter `http://localhost:4200` erreichbar und verwendet die API auf `http://localhost:8080`. Das Backend und PostgreSQL können wie in Abschnitt 4.2 gestartet werden.

Die Übersicht und beide direkten Routen wurden in Opera geprüft. Auch die beiden API-Abfragen lieferten HTTP 200. Alle sechs Frontend-Tests bestanden.
