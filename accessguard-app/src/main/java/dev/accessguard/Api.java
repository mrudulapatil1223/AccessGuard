package dev.accessguard;

import java.security.Principal;
import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api")
class Api {
    private final IdentityStore store;

    Api(IdentityStore store) {
        this.store = store;
    }

    @GetMapping("/session")
    Object session(Principal principal, CsrfToken csrf) {
        return Map.of("user", actor(principal), "csrf", csrf.getToken());
    }

    @GetMapping("/dashboard")
    Object dashboard(Principal principal) {
        store.require(actor(principal), "DASHBOARD");
        return Map.of("status", "ready");
    }

    @GetMapping("/profile")
    Object profile(Principal principal) {
        var actor = actor(principal);
        store.require(actor, "PROFILE");
        return actor;
    }

    @GetMapping("/users")
    Object users(Principal principal) {
        store.require(actor(principal), "DIRECTORY");
        return store.directory();
    }

    @GetMapping("/users/{username}")
    Object user(Principal principal, @PathVariable String username) {
        store.require(actor(principal), "EDIT_USER");
        return store.account(username);
    }

    @PostMapping("/users")
    @ResponseStatus(HttpStatus.CREATED)
    Object create(Principal principal, @RequestBody Map<String, String> data) {
        return store.create(actor(principal), field(data, "username"), field(data, "name"),
                field(data, "password"), field(data, "department"));
    }

    @PutMapping("/users/{username}")
    Object edit(Principal principal, @PathVariable String username, @RequestBody Map<String, String> data) {
        return store.edit(actor(principal), username, field(data, "name"), flag(data, "enabled"));
    }

    @PutMapping("/users/{username}/role")
    Object assign(Principal principal, @PathVariable String username, @RequestBody Map<String, String> data) {
        return store.assign(actor(principal), username, field(data, "role"));
    }

    @DeleteMapping("/users/{username}")
    Object delete(Principal principal, @PathVariable String username) {
        store.delete(actor(principal), username);
        return Map.of("status", "deleted");
    }

    @GetMapping("/permissions")
    Object permissions(Principal principal) {
        store.require(actor(principal), "MODIFY_PERMISSIONS");
        return store.roles();
    }

    @PutMapping("/permissions/{role}/{permission}")
    Object modify(Principal principal, @PathVariable String role, @PathVariable String permission,
                  @RequestBody Map<String, String> data) {
        store.modify(actor(principal), role, permission, flag(data, "allowed"));
        return Map.of("status", "updated");
    }

    @GetMapping("/requests")
    Object own(Principal principal) {
        return store.requests(actor(principal), false);
    }

    @GetMapping("/approvals")
    Object review(Principal principal) {
        return store.requests(actor(principal), true);
    }

    @PostMapping("/requests")
    @ResponseStatus(HttpStatus.CREATED)
    Object submit(Principal principal, @RequestBody Map<String, String> data) {
        return Map.of("id", store.submit(actor(principal), field(data, "permission")), "status", "Pending");
    }

    @PostMapping("/requests/{request}/decision")
    Object decision(Principal principal, @PathVariable String request, @RequestBody Map<String, String> data) {
        String status = field(data, "status");
        store.decide(actor(principal), request, status);
        return Map.of("status", status);
    }

    @DeleteMapping("/requests/{request}")
    Object cancel(Principal principal, @PathVariable String request) {
        store.cancel(actor(principal), request);
        return Map.of("status", "Cancelled");
    }

    @GetMapping("/audit")
    Object audit(Principal principal) {
        store.require(actor(principal), "AUDIT");
        return store.auditLog();
    }

    @GetMapping("/resources/{permission}")
    Object resource(Principal principal, @PathVariable String permission) {
        if (!IdentityStore.REQUESTABLE.contains(permission)) throw new ResponseStatusException(HttpStatus.NOT_FOUND);
        store.require(actor(principal), permission);
        return Map.of("resource", permission);
    }

    private IdentityStore.Account actor(Principal principal) {
        return store.account(principal.getName());
    }

    private static String field(Map<String, String> data, String key) {
        return data.get(key) == null ? "" : data.get(key);
    }

    private static boolean flag(Map<String, String> data, String key) {
        return switch (field(data, key)) {
            case "true" -> true;
            case "false" -> false;
            default -> throw new ResponseStatusException(HttpStatus.BAD_REQUEST);
        };
    }
}
