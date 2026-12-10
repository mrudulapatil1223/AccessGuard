# Interview guide

1. **What is RBAC?** It maps users to roles and roles to the permissions needed for their responsibilities.
2. **How do authentication and authorization differ?** Authentication identifies the principal. Authorization decides which operations that principal can perform.
3. **What is a page object?** It wraps page locators and interactions behind methods tests call.
4. **Why use explicit waits?** They wait for a specific browser state with a bounded timeout.
5. **What does a DataProvider do?** It supplies arguments for independent TestNG invocations.
6. **Why keep the matrix separate?** Comparing the app with an independently maintained requirement can detect incorrect app mappings.
7. **What does a hidden menu establish?** It shows presentation behavior. A server response establishes whether the operation is enforced.
8. **When does the API return 401?** When a protected request lacks a valid authenticated session.
9. **When does it return 403?** When permission or CSRF enforcement rejects the request.
10. **When does it return 404?** When an authorized request refers to an absent resource.
11. **What does JDBC add?** It checks persisted role, permission, request and audit state.
12. **Why use prepared statements?** They bind data separately from SQL syntax.
13. **How does parallel execution stay isolated?** Each worker uses a thread-local browser, and mutable fixtures get unique usernames.
14. **What invalidates sessions?** Logout, timeout, role changes and account revisions can invalidate a session.
15. **How are passwords stored?** BCrypt stores salted hashes and verifies passwords during sign-in.
16. **How does manager scope work?** The requester must be in the manager's department and must be a different user.
17. **How does revocation work?** The approved request changes to Revoked, which removes its effective permission.
18. **What is the highest severity matrix outcome?** A permitted server action where expected access was Deny.
19. **How do reports help triage?** They show the role, permission, HTTP outcomes, JDBC mapping and sanitized evidence.
20. **How does CI run the tests?** It starts the portal and MySQL with Compose, checks readiness, then runs TestNG suites and uploads artifacts.
21. **How do you prove the matrix engine catches defects?** A unit test supplies a simulated allowed response for a denied operation.
22. **Why inspect the packaged JAR?** It records the dependency versions actually bundled for deployment.
