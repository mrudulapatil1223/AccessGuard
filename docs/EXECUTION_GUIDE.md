# Execution guide

Install Java 17, Maven, Docker Compose and a supported browser. Copy .env.example to .env for the local demo.

```powershell
Copy-Item .env.example .env
docker compose up --build -d --wait
./scripts/check-ready.ps1
$env:AG_TEST_DB_URL='jdbc:mysql://127.0.0.1:3307/accessguard'
$env:AG_TEST_DB_USER='accessguard'
$env:AG_TEST_DB_PASSWORD='local-demo-db-only'
mvn -pl automation-framework test '-Dsuite=smoke'
mvn -pl automation-framework test '-Dsuite=regression'
```

Set AG_DEMO_PASSWORD when using a different demo password. Suite names include unit, smoke, regression, authentication, authorization, provisioning, api, database and integration. Set browser to chrome, firefox or edge and headless to false for a visible window. Selenium Manager discovers browser drivers or downloads a matching driver.

To run locally without Docker, build with `mvn -pl accessguard-app package` and run `java -jar accessguard-app/target/accessguard-app-1.0.0.jar`. The default embedded database supports smoke and authentication. Suites with JDBC checks, including the API workflow cases, require a shared database. For an embedded cross-process database, set AG_DB_URL and AG_TEST_DB_URL to the same absolute JDBC URL, using `jdbc:h2:file:C:/path/to/data;MODE=MySQL;AUTO_SERVER=TRUE`. Use a disposable database. Set `-DbaseUrl=http://127.0.0.1:18080` if the portal uses port 18080.

Run dependency review and inspect the package before publishing. The verification workflow checks Maven's resolved dependencies and the packaged JAR inventory against OSV. To reproduce the scan, install Node.js 22 or later and run the commands below from the repository root.

```powershell
mvn package
mvn dependency:tree '-DoutputType=json' '-DoutputFile=target/dependencies.json'
jar tf accessguard-app/target/accessguard-app-1.0.0.jar | Set-Content -Encoding ASCII target/bundled-jar.txt
node scripts/scan-maven.mjs target/osv-maven.json target/bundled-jar.txt accessguard-app/target/dependencies.json automation-framework/target/dependencies.json
```

Before publishing updates to `mrudulapatil1223/AccessGuard`, verify that regression and the dependency scan pass, scan tracked files and Git history for secrets, and review the evidence.

Reports are written under automation-framework/target/reports. Use the timestamp for the intended run. A failed browser launch can leave the screenshot column empty.
