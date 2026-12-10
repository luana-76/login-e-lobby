package com.survivorauth.client;

/**
 * Estado de sobrevivência mostrado na barra inferior do lobby (água, temperatura, infecção). Só cliente.
 * Saúde e comida vêm direto do jogador; estes três não existem no mod, então começam no estado saudável
 * e podem ser atualizados por quem controlar esses sistemas (ex.: um pacote vindo do servidor) chamando set(...).
 */
final class SurvivalVitals {
    private static volatile int water = 100;
    private static volatile float temperature = 36.6f;
    private static volatile int infection = 0;

    static int water() {
        return water;
    }

    static float temperature() {
        return temperature;
    }

    static int infection() {
        return infection;
    }

    static void set(int waterPct, float tempCelsius, int infectionPct) {
        water = Math.max(0, Math.min(100, waterPct));
        temperature = tempCelsius;
        infection = Math.max(0, Math.min(100, infectionPct));
    }

    private SurvivalVitals() {}
}
