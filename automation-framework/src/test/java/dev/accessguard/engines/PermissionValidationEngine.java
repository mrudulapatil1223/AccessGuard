package dev.accessguard.engines;

import dev.accessguard.models.PermissionCase;

public final class PermissionValidationEngine {
    public enum Status {
        PASS, UNEXPECTED_ACCESS_GRANTED, EXPECTED_ACCESS_MISSING, UI_AND_API_MISMATCH,
        DATABASE_PERMISSION_MISMATCH, VALIDATION_ERROR;

        public String label() { return name().replace('_', ' '); }
    }

    public record Result(PermissionCase test, Boolean menu, Integer page, Integer api, Boolean db,
                         Status status, String evidence) {
        public String severity() {
            return switch (status) {
                case UNEXPECTED_ACCESS_GRANTED -> "High";
                case PASS -> "None";
                default -> "Medium";
            };
        }

        public boolean violation() {
            return status == Status.UNEXPECTED_ACCESS_GRANTED;
        }
    }

    public Result compare(PermissionCase test, Boolean menu, Integer page, Integer api, Boolean db, String evidence) {
        Status status;
        if (!test.allowed() && (granted(page) || granted(api))) status = Status.UNEXPECTED_ACCESS_GRANTED;
        else if (menu == null || db == null || !recognized(page) || !recognized(api)) status = Status.VALIDATION_ERROR;
        else if (menu != granted(page) || granted(page) != granted(api)) status = Status.UI_AND_API_MISMATCH;
        else if (test.allowed() && !granted(api)) status = Status.EXPECTED_ACCESS_MISSING;
        else if (db != test.allowed()) status = Status.DATABASE_PERMISSION_MISMATCH;
        else status = Status.PASS;
        return new Result(test, menu, page, api, db, status, evidence);
    }

    private static boolean granted(Integer http) { return http != null && (http == 200 || http == 201); }

    private static boolean recognized(Integer http) { return granted(http) || Integer.valueOf(403).equals(http); }
}
