# AccessGuard – Enterprise Role-Based Access Control Automation Framework

[![CI status](https://github.com/mrudulapatil1223/AccessGuard/actions/workflows/verification.yml/badge.svg?branch=main)](https://github.com/mrudulapatil1223/AccessGuard/actions/workflows/verification.yml)

Developed by Mrudula Patil
Copyright © 2026 Mrudula Patil. All rights reserved.

AccessGuard is a fictional enterprise identity portal and test framework. It checks that users can perform their assigned work and that server-side rules enforce the same permissions shown in the browser. The independent permission matrix covers 13 permissions across Administrator, Manager and Employee.

```mermaid
flowchart LR
    CSV[Expected permission CSV] --> Engine[TestNG matrix engine]
    Engine --> Browser[Selenium page objects]
    Engine --> API[REST Assured]
    Engine --> JDBC[Prepared JDBC queries]
    Browser --> App[Spring Boot portal]
    API --> App
    App --> DB[(MySQL)]
    JDBC --> DB
    Engine --> Reports[HTML and Excel reports]
```

The stack includes Java 17, Maven, Spring Boot and Spring Security, Thymeleaf, JavaScript, Selenium 4, TestNG, REST Assured, JDBC, MySQL, Apache POI, ExtentReports, SLF4J/Logback, Docker Compose and GitHub Actions.

- `accessguard-app/` contains the portal, security configuration and JDBC persistence.
- `automation-framework/` contains page objects, the validation engine, tests, suites and reporting.
- `.github/workflows/` defines regression and dependency review.
- [Business rules and full role matrix](docs/ROLE_PERMISSION_MATRIX.md)
- [Architecture and session policy](docs/ARCHITECTURE.md)
- [Scenario catalog](docs/TEST_SCENARIOS.md)
- [Execution, troubleshooting and publishing](docs/EXECUTION_GUIDE.md)
- [Interview questions and answers](docs/INTERVIEW_GUIDE.md)

Start the portal with `docker compose up --build -d --wait` after copying `.env.example` to `.env`. Open http://127.0.0.1:8080/login and sign in as `admin`, `manager` or `employee` using the fictional password from the example. Use the JDBC settings in the execution guide before running regression.

```powershell
mvn -pl automation-framework test '-Dsuite=unit'
mvn -pl automation-framework test '-Dsuite=regression' '-Dbrowser=chrome'
```

The suite targets a loopback demo origin. Use a fresh local database for repeatable fixture data. The default accounts and local HTTP endpoints are intended for the demo. Firefox and Edge require compatible browsers and drivers. Request grants apply on the next request, while account changes force reauthentication.

CI runs smoke and regression tests against the Compose stack and uploads timestamped HTML, Excel, screenshots and logs. The dependency review job records the packaged Tomcat version and fails for reported vulnerabilities. Resolve findings and verify regression before publication.

## Verified execution

On 10 December 2026, the parallel regression on headless Chrome and MySQL 8.4.11 passed all 59 cases. The regression covered 39 role-permission combinations and detected zero access violations. Local smoke passed 5 of 5 cases on Chrome 154 and 5 of 5 on Edge 158. [Open the sample HTML report](docs/evidence/sample-execution.html).

![AccessGuard login](docs/evidence/login.png)
![Administrator dashboard](docs/evidence/portal.png)
![Regression report](docs/evidence/report.png)

The executable JAR contains Tomcat 11.0.30 with Spring Boot 4.2.0 on Temurin 17.0.21.1. The build used Maven 3.10.2. The OSV scan checked 131 resolved or bundled dependency versions and returned zero findings. The GitHub Actions workflow passed schema validation. Local verification used native MySQL. Docker Compose was reviewed as configuration and Docker was unavailable on the verification machine. Firefox execution remains unverified because Firefox was unavailable.

## Interview walkthrough

In an interview, walk through a denied Employee directory case. The CSV supplies the expectation, Selenium checks navigation and the target page, REST Assured checks the operation, and JDBC confirms the account and role mapping. A successful API response in that case is a high-severity finding.
