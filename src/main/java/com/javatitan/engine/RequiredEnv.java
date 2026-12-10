package com.javatitan.engine;

public final class RequiredEnv {
    private RequiredEnv() {}

    public static String get(String name) {
        String value = System.getenv(name);
        if (value == null || value.isBlank()) {
            throw new IllegalStateException(name + " obrigatorio. Nao existe credencial padrao.");
        }
        return value.trim();
    }

    public static String requireValue(String name, String value) {
        if (value == null || value.isBlank()) {
            throw new IllegalStateException(name + " obrigatorio. Nao existe credencial padrao.");
        }
        if (value.trim().length() < 12) {
            throw new IllegalStateException(name + " deve ter pelo menos 12 caracteres.");
        }
        return value.trim();
    }
}
