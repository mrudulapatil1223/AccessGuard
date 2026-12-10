package dev.accessguard.models;

public record PermissionCase(String role, String account, String permission, String page, boolean allowed) {}
