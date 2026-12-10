# Architecture

The portal renders navigation using Spring Security's authenticated principal and JDBC permission mappings. Controllers authorize every route and API operation. Request grants are distinct from role permissions and are checked on each protected request. Thymeleaf escapes rendered values and JavaScript uses text nodes for API data.

Account changes rotate a random revision. The next request through an old session invalidates that session and requires sign-in. Approved and revoked request grants take effect on the next request without a sign-in. Logout invalidates the session. Passwords use BCrypt and state changes require CSRF tokens.

Managers review requests from their own department. Both reviewer roles are forbidden from reviewing their own requests. Only administrators revoke approved grants. Each decision changes the request status and writes an audit entry in one transaction.

The automation module reads an independent CSV. A Selenium page object checks navigation and renders target pages, REST Assured checks HTTP outcomes, and JDBC checks account and permission mappings with prepared statements. Unique account fixtures isolate mutating lifecycle tests. An operation handler in MatrixTest implements the HTTP probe for each permission.

Reports use sanitized outcomes. The HTML dashboard embeds failure screenshots. ExtentReports provides a secondary test view, and Apache POI produces the Excel workbook.
