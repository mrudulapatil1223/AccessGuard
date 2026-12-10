package dev.accessguard;

import java.security.Principal;
import java.util.Map;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.ResponseBody;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.http.HttpStatus;

@Controller
class Portal {
    private static final Map<String, String> PAGES = Map.ofEntries(
            Map.entry("dashboard", "DASHBOARD"), Map.entry("profile", "PROFILE"),
            Map.entry("directory", "DIRECTORY"), Map.entry("create", "CREATE_USER"),
            Map.entry("edit", "EDIT_USER"), Map.entry("delete", "DELETE_USER"),
            Map.entry("roles", "ASSIGN_ROLE"), Map.entry("permissions", "MODIFY_PERMISSIONS"),
            Map.entry("request", "SUBMIT_REQUEST"), Map.entry("requests", "OWN_REQUESTS"),
            Map.entry("approve", "APPROVE_REQUEST"), Map.entry("reject", "REJECT_REQUEST"),
            Map.entry("audit", "AUDIT"));

    private final IdentityStore store;
    private final JdbcTemplate db;

    Portal(IdentityStore store, JdbcTemplate db) {
        this.store = store;
        this.db = db;
    }

    @GetMapping("/health")
    @ResponseBody
    Map<String, String> health() {
        db.queryForObject("SELECT 1", Integer.class);
        return Map.of("status", "UP");
    }

    @GetMapping("/login")
    String login() {
        return "login";
    }

    @GetMapping("/")
    String home() {
        return "redirect:/portal/dashboard";
    }

    @GetMapping("/portal/{page}")
    String page(@PathVariable String page, Principal principal, Model model) {
        String permission = PAGES.get(page);
        if (permission == null) throw new ResponseStatusException(HttpStatus.NOT_FOUND);
        var actor = store.account(principal.getName());
        store.require(actor, permission);
        model.addAttribute("actor", actor);
        model.addAttribute("page", page);
        model.addAttribute("navigation", PAGES.entrySet().stream()
                .filter(entry -> store.allows(actor, entry.getValue()))
                .map(Map.Entry::getKey).sorted().toList());
        model.addAttribute("resources", IdentityStore.REQUESTABLE.stream()
                .filter(item -> store.allows(actor, item)).sorted().toList());
        return "portal";
    }
}
