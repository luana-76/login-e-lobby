package com.survivorauth.net;

/**
 * Regras de cadastro (usadas pelo cliente, para avisar na hora, e pelo servidor, que é quem manda de verdade).
 *  - Usuário: 5 a 16 caracteres, só letras (sem acento), números e "_".
 *  - Senha: mínimo 8 caracteres, com maiúscula, minúscula, número e caractere especial, sem espaços.
 */
public final class Credentials {
    public static final int OK = -1;
    public static final int USER_MIN = 5;
    public static final int USER_MAX = 16;
    public static final int PASS_MIN = 8;
    public static final int PASS_MAX = 64;

    /** Retorna OK ou AuthState.USER_INVALID. */
    public static int checkUsername(String user) {
        if (user == null || user.length() < USER_MIN || user.length() > USER_MAX) return AuthState.USER_INVALID;
        for (int i = 0; i < user.length(); i++) {
            char c = user.charAt(i);
            boolean ok = (c >= 'a' && c <= 'z') || (c >= 'A' && c <= 'Z') || (c >= '0' && c <= '9') || c == '_';
            if (!ok) return AuthState.USER_INVALID;
        }
        return OK;
    }

    /** Retorna OK, AuthState.TOO_SHORT (menos de 8) ou AuthState.WEAK_PASSWORD (falta algum tipo de caractere). */
    public static int checkPassword(String pass) {
        if (pass == null || pass.length() < PASS_MIN) return AuthState.TOO_SHORT;
        if (pass.length() > PASS_MAX) return AuthState.WEAK_PASSWORD;
        boolean lower = false, upper = false, digit = false, special = false;
        for (int i = 0; i < pass.length(); i++) {
            char c = pass.charAt(i);
            if (Character.isWhitespace(c)) return AuthState.WEAK_PASSWORD;
            if (Character.isLowerCase(c)) lower = true;
            else if (Character.isUpperCase(c)) upper = true;
            else if (Character.isDigit(c)) digit = true;
            else special = true;
        }
        return lower && upper && digit && special ? OK : AuthState.WEAK_PASSWORD;
    }

    private Credentials() {}
}
