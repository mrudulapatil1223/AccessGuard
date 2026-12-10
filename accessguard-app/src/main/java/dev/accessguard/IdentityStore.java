package dev.accessguard;

import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
class IdentityStore {
    static final Set<String> REQUESTABLE = Set.of("REPORT_EXPORT", "PROJECT_DATA");
    private static final List<String> BASIC = List.of("DASHBOARD", "PROFILE", "SUBMIT_REQUEST", "OWN_REQUESTS");
    private static final List<String> REVIEW = List.of("DIRECTORY", "APPROVE_REQUEST", "REJECT_REQUEST");
    private static final List<String> ADMIN = List.of("CREATE_USER", "EDIT_USER", "DELETE_USER", "ASSIGN_ROLE",
            "MODIFY_PERMISSIONS", "AUDIT");
    private final JdbcTemplate db;
    private final PasswordEncoder encoder;

    IdentityStore(JdbcTemplate db, PasswordEncoder encoder) {
        this.db = db;
        this.encoder = encoder;
    }

    @Bean
    ApplicationRunner seed() {
        return args -> {
            if (db.queryForObject("SELECT COUNT(*) FROM roles", Integer.class) != 0) return;
            for (String role : List.of("Administrator", "Manager", "Employee")) {
                db.update("INSERT INTO roles VALUES (?)", role);
            }
            for (var group : List.of(BASIC, REVIEW, ADMIN, REQUESTABLE)) {
                for (String permission : group) db.update("INSERT INTO permissions VALUES (?)", permission);
            }
            for (String role : List.of("Administrator", "Manager", "Employee")) {
                for (String permission : BASIC) grant(role, permission);
                if (!role.equals("Employee")) for (String permission : REVIEW) grant(role, permission);
                if (role.equals("Administrator")) for (String permission : ADMIN) grant(role, permission);
            }
            String secret = System.getenv().getOrDefault("AG_DEMO_PASSWORD", "FictionalLocalDemo17!");
            add("admin", "Avery Morgan", secret, "Administrator", "Operations", true);
            add("manager", "Jordan Ellis", secret, "Manager", "Operations", true);
            add("employee", "Casey Patel", secret, "Employee", "Operations", true);
            add("remote", "Taylor Wells", secret, "Employee", "Research", true);
            add("disabled", "Robin Chen", secret, "Employee", "Operations", false);
        };
    }

    record Account(String username, String displayName, String role, String department, boolean enabled) {}
    record Identity(Account account, String hash, String revision) {}

    private void grant(String role, String permission) {
        db.update("INSERT INTO role_permissions VALUES (?, ?)", role, permission);
    }

    Identity identity(String username) {
        return db.query("SELECT * FROM accounts WHERE username = ?", (row, index) -> new Identity(
                new Account(row.getString("username"), row.getString("display_name"), row.getString("role_name"),
                        row.getString("department"), row.getBoolean("enabled")),
                row.getString("password_hash"), row.getString("revision")), username).stream().findFirst().orElse(null);
    }

    Account account(String username) {
        Identity identity = identity(username);
        if (identity == null) throw new ResponseStatusException(HttpStatus.NOT_FOUND);
        return identity.account();
    }

    boolean allows(Account account, String permission) {
        return db.queryForObject("SELECT COUNT(*) FROM role_permissions WHERE role_name=? AND permission_name=?",
                Integer.class, account.role(), permission) > 0
                || db.queryForObject("SELECT COUNT(*) FROM access_requests WHERE requester=? AND permission_name=? AND status='Approved'",
                Integer.class, account.username(), permission) > 0;
    }

    void require(Account account, String permission) {
        if (!allows(account, permission)) throw new AccessDeniedException("Permission required");
    }

    List<Map<String, Object>> directory() {
        return db.queryForList("SELECT username, display_name, role_name, department, enabled FROM accounts ORDER BY username");
    }

    List<Map<String, Object>> roles() {
        return db.queryForList("SELECT role_name, permission_name FROM role_permissions ORDER BY role_name, permission_name");
    }

    List<Map<String, Object>> auditLog() {
        return db.queryForList("SELECT occurred_at, actor, action_name, subject FROM audit_events ORDER BY occurred_at DESC");
    }

    void add(String username, String name, String password, String role, String department, boolean enabled) {
        db.update("INSERT INTO accounts VALUES (?, ?, ?, ?, ?, ?, ?)", username, name, encoder.encode(password),
                role, department, enabled, id());
    }

    @Transactional
    Account create(Account actor, String username, String name, String password, String department) {
        require(actor, "CREATE_USER");
        if (!username.matches("[a-z][a-z0-9_-]{2,47}") || name.isBlank() || name.length() > 100
                || password.length() < 12 || password.getBytes(java.nio.charset.StandardCharsets.UTF_8).length > 72
                || !Set.of("Operations", "Research").contains(department)) throw bad();
        try {
            add(username, name, password, "Employee", department, true);
        } catch (DuplicateKeyException conflict) {
            throw new ResponseStatusException(HttpStatus.CONFLICT);
        }
        audit(actor, "CREATE_USER", username);
        return account(username);
    }

    @Transactional
    Account edit(Account actor, String username, String name, boolean enabled) {
        require(actor, "EDIT_USER");
        Account original = account(username);
        if (name.isBlank() || name.length() > 100 || (!enabled && original.role().equals("Administrator"))) throw bad();
        db.update("UPDATE accounts SET display_name=?, enabled=?, revision=? WHERE username=?",
                name, enabled, id(), username);
        audit(actor, "EDIT_USER", username);
        return account(username);
    }

    @Transactional
    Account assign(Account actor, String username, String role) {
        require(actor, "ASSIGN_ROLE");
        if (account(username).role().equals("Administrator") || !Set.of("Manager", "Employee").contains(role)) throw bad();
        db.update("UPDATE accounts SET role_name=?, revision=? WHERE username=?", role, id(), username);
        audit(actor, "ASSIGN_ROLE", username);
        return account(username);
    }

    @Transactional
    void delete(Account actor, String username) {
        require(actor, "DELETE_USER");
        if (account(username).role().equals("Administrator")) throw bad();
        db.update("DELETE FROM access_requests WHERE requester=?", username);
        db.update("DELETE FROM accounts WHERE username=?", username);
        audit(actor, "DELETE_USER", username);
    }

    @Transactional
    void modify(Account actor, String role, String permission, boolean allowed) {
        require(actor, "MODIFY_PERMISSIONS");
        if (!Set.of("Manager", "Employee").contains(role) || !REQUESTABLE.contains(permission)) throw bad();
        if (allowed) {
            try {
                grant(role, permission);
            } catch (DuplicateKeyException duplicate) {
                return;
            }
        } else {
            db.update("DELETE FROM role_permissions WHERE role_name=? AND permission_name=?", role, permission);
        }
        audit(actor, "MODIFY_PERMISSIONS", role + "/" + permission);
    }

    List<Map<String, Object>> requests(Account actor, boolean review) {
        if (!review) {
            require(actor, "OWN_REQUESTS");
            return db.queryForList("SELECT id, permission_name, status, reviewer FROM access_requests WHERE requester=?",
                    actor.username());
        }
        if (!allows(actor, "APPROVE_REQUEST") && !allows(actor, "REJECT_REQUEST"))
            throw new AccessDeniedException("Review permission required");
        return db.queryForList("""
                SELECT r.id, r.requester, r.permission_name, r.status, r.reviewer
                FROM access_requests r JOIN accounts a ON a.username=r.requester
                WHERE r.requester<>? AND (?='Administrator' OR a.department=?)
                """, actor.username(), actor.role(), actor.department());
    }

    @Transactional
    String submit(Account actor, String permission) {
        require(actor, "SUBMIT_REQUEST");
        if (!REQUESTABLE.contains(permission)) throw bad();
        String request = id();
        try {
            db.update("INSERT INTO access_requests (id, requester, permission_name, status) VALUES (?,?,?,'Pending')",
                    request, actor.username(), permission);
        } catch (DuplicateKeyException duplicate) {
            throw new ResponseStatusException(HttpStatus.CONFLICT);
        }
        audit(actor, "SUBMIT_REQUEST", request);
        return request;
    }

    @Transactional
    void cancel(Account actor, String request) {
        require(actor, "SUBMIT_REQUEST");
        if (db.update("DELETE FROM access_requests WHERE id=? AND requester=? AND status='Pending'",
                request, actor.username()) != 1) throw new ResponseStatusException(HttpStatus.NOT_FOUND);
        audit(actor, "CANCEL_REQUEST", request);
    }

    @Transactional
    void decide(Account actor, String request, String decision) {
        switch (decision) {
            case "Approved" -> require(actor, "APPROVE_REQUEST");
            case "Rejected" -> require(actor, "REJECT_REQUEST");
            case "Revoked" -> require(actor, "MODIFY_PERMISSIONS");
            default -> throw bad();
        }
        var requesters = db.queryForList("SELECT requester FROM access_requests WHERE id=?", String.class, request);
        if (requesters.isEmpty()) throw new ResponseStatusException(HttpStatus.NOT_FOUND);
        Account requester = account(requesters.get(0));
        if (requester.username().equals(actor.username())
                || (!actor.role().equals("Administrator") && !actor.department().equals(requester.department())))
            throw new AccessDeniedException("Request is outside review scope");
        String from = decision.equals("Revoked") ? "Approved" : "Pending";
        if (db.update("UPDATE access_requests SET status=?, reviewer=? WHERE id=? AND status=?",
                decision, actor.username(), request, from) != 1)
            throw new ResponseStatusException(HttpStatus.CONFLICT);
        audit(actor, decision.toUpperCase(java.util.Locale.ROOT), request);
    }

    private void audit(Account actor, String action, String subject) {
        db.update("INSERT INTO audit_events (id,actor,action_name,subject) VALUES (?,?,?,?)",
                id(), actor.username(), action, subject);
    }

    private static ResponseStatusException bad() {
        return new ResponseStatusException(HttpStatus.BAD_REQUEST);
    }

    private static String id() {
        return UUID.randomUUID().toString();
    }
}
