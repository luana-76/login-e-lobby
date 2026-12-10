package com.survivorauth.client;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;

import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;

/**
 * Eventos mostrados na janela do cartão "Mundo de Eventos" (MainMenuScreen).
 * Conteúdo demonstrativo: troque os textos/números aqui para mudar o que aparece em cada página.
 *
 * image: 0 = card_events, 1 = card_missions, 2 = card_shop, 3 = card_season, 4 = card_server.
 */
final class EventData {
    record Objective(String title, String desc, int cur, int max) {}

    /** Recompensa da coluna lateral (ícone + título + linha colorida opcional). */
    record Side(Item icon, String title, String sub, int subColor) {}

    /** Recompensa da fileira "Recompensas do evento". */
    record Reward(Item icon, String line1, String line2) {}

    record Event(String title, String status, int statusColor, int image, String desc,
                 Objective[] objectives, Side[] side, Reward[] rewards,
                 String start, String end, String type, String participants, String reset) {}

    private static final int RED = 0xFFD0453A, PURPLE = 0xFFB56BFF, GOLD = 0xFFFFC34D, GREEN = 0xFF63D17A, YELLOW = 0xFFE2C94D;
    private static final DateTimeFormatter DAY = DateTimeFormatter.ofPattern("dd/MM/yyyy");

    private static String day(int plusDays, String time) {
        return LocalDate.now().plusDays(plusDays).format(DAY) + "  " + time;
    }

    private static Objective o(String t, String d, int cur, int max) {
        return new Objective(t, d, cur, max);
    }

    private static Side sd(Item i, String t, String s, int c) {
        return new Side(i, t, s, c);
    }

    private static Reward r(Item i, String a, String b) {
        return new Reward(i, a, b);
    }

    static final Event[] ALL = {
            new Event("EVENTO: APOCALIPSE", "EVENTOS ATIVOS", RED, 0,
                    "O mundo entrou em colapso. Recursos são escassos e o perigo está em toda parte. "
                            + "Participe deste evento especial, complete objetivos e garanta recompensas exclusivas.",
                    new Objective[] {
                            o("SOBREVIVENTE", "Sobreviva por 60 minutos no total.", 32, 60),
                            o("COLETOR", "Colete 100 itens.", 58, 100),
                            o("CAÇADOR", "Elimine 25 jogadores.", 9, 25),
                            o("EXPLORADOR", "Visite 10 locais no mapa.", 6, 10)},
                    new Side[] {
                            sd(Items.EXPERIENCE_BOTTLE, "2500 XP", "", 0),
                            sd(Items.BARREL, "CAIXA SUPRIMENTOS", "x1", RED),
                            sd(Items.CROSSBOW, "SKIN EXCLUSIVA", "RIFLE – SOMBRA", RED),
                            sd(Items.CHEST, "MOCHILA TÁTICA", "PADRÃO MILITAR", RED)},
                    new Reward[] {
                            r(Items.LEATHER_HELMET, "SKIN", "SOBREVIVENTE"),
                            r(Items.CHEST, "MOCHILA", "APOCALIPSE"),
                            r(Items.CROSSBOW, "ARMA", "EXCLUSIVA"),
                            r(Items.BARREL, "CAIXA", "ÉPICA"),
                            r(Items.EXPERIENCE_BOTTLE, "XP EXTRA", "+50% (1H)")},
                    day(-3, "18:00"), day(11, "23:59"), "GLOBAL", "1.254", "12H 45M"),

            new Event("HORDA NOTURNA", "COMEÇA EM 15 MIN", PURPLE, 3,
                    "Uma horda foi avistada nos arredores da cidade. Reúna seu time, fortifique a posição "
                            + "e sobreviva até o amanhecer.",
                    new Objective[] {
                            o("DEFENSOR", "Sobreviva até o fim da horda.", 0, 1),
                            o("EXTERMINADOR", "Elimine 80 zumbis.", 0, 80),
                            o("EM EQUIPE", "Fique 10 min com 2 aliados.", 0, 10),
                            o("SEM BAIXAS", "Termine sem morrer.", 0, 1)},
                    new Side[] {
                            sd(Items.EXPERIENCE_BOTTLE, "3000 XP", "", 0),
                            sd(Items.GOLDEN_APPLE, "KIT MÉDICO", "x3", PURPLE),
                            sd(Items.IRON_SWORD, "SKIN EXCLUSIVA", "MACHETE – NOITE", PURPLE),
                            sd(Items.CLOCK, "BOOST DE XP", "+25% (2H)", PURPLE)},
                    new Reward[] {
                            r(Items.GOLDEN_APPLE, "KIT", "MÉDICO"),
                            r(Items.ARROW, "MUNIÇÃO", "PESADA"),
                            r(Items.IRON_SWORD, "ARMA", "NOTURNA"),
                            r(Items.BARREL, "CAIXA", "RARA"),
                            r(Items.EXPERIENCE_BOTTLE, "XP EXTRA", "+25% (2H)")},
                    day(0, "21:00"), day(0, "23:30"), "EQUIPE", "312", "3H 10M"),

            new Event("AIRDROP MILITAR", "EM 1 HORA", GOLD, 2,
                    "Suprimentos detectados em uma zona aberta. Seja o primeiro a chegar, mas cuidado: "
                            + "outros sobreviventes também viram o paraquedas.",
                    new Objective[] {
                            o("RASTREADOR", "Chegue até o airdrop.", 0, 1),
                            o("SAQUEADOR", "Abra 3 caixas militares.", 0, 3),
                            o("ESCOLTA", "Leve o loot à zona segura.", 0, 1),
                            o("DEFENSOR", "Elimine 5 jogadores no local.", 0, 5)},
                    new Side[] {
                            sd(Items.EXPERIENCE_BOTTLE, "1800 XP", "", 0),
                            sd(Items.BARREL, "CAIXA MILITAR", "x2", GOLD),
                            sd(Items.CROSSBOW, "SKIN EXCLUSIVA", "RIFLE – CAMPO", GOLD),
                            sd(Items.IRON_CHESTPLATE, "COLETE", "PLACAS PESADAS", GOLD)},
                    new Reward[] {
                            r(Items.BARREL, "CAIXA", "MILITAR"),
                            r(Items.IRON_CHESTPLATE, "COLETE", "BALÍSTICO"),
                            r(Items.CROSSBOW, "ARMA", "RARA"),
                            r(Items.ARROW, "MUNIÇÃO", "EXTRA"),
                            r(Items.EXPERIENCE_BOTTLE, "XP EXTRA", "+50% (1H)")},
                    day(0, "20:00"), day(0, "20:45"), "GLOBAL", "874", "1H 05M"),

            new Event("COMBOIO DE SUPRIMENTOS", "EM ANDAMENTO", GREEN, 1,
                    "Comboio abandonado próximo à rodovia. Recolha os suprimentos antes que a horda chegue "
                            + "e leve tudo em segurança.",
                    new Objective[] {
                            o("BATEDOR", "Encontre o comboio.", 1, 1),
                            o("CARREGADOR", "Colete 40 suprimentos.", 18, 40),
                            o("MECÂNICO", "Recupere 3 peças de veículo.", 1, 3),
                            o("RESGATE", "Reviva 2 aliados.", 0, 2)},
                    new Side[] {
                            sd(Items.EXPERIENCE_BOTTLE, "1500 XP", "", 0),
                            sd(Items.CHEST, "CAIXA SUPRIMENTOS", "x1", GREEN),
                            sd(Items.IRON_PICKAXE, "FERRAMENTAS", "KIT MECÂNICO", GREEN),
                            sd(Items.COMPASS, "BÚSSOLA", "RARA", GREEN)},
                    new Reward[] {
                            r(Items.CHEST, "CAIXA", "SUPRIMENTOS"),
                            r(Items.IRON_PICKAXE, "KIT", "MECÂNICO"),
                            r(Items.COMPASS, "BÚSSOLA", "RARA"),
                            r(Items.GOLDEN_APPLE, "KIT", "MÉDICO"),
                            r(Items.EXPERIENCE_BOTTLE, "XP EXTRA", "+25% (1H)")},
                    day(-1, "10:00"), day(2, "23:59"), "GLOBAL", "2.031", "5H 20M"),

            new Event("ZONA RADIOATIVA", "EM 2 HORAS", YELLOW, 4,
                    "Atividade incomum detectada na usina. Entre equipado: a radiação cobra um preço alto "
                            + "de quem não se prepara.",
                    new Objective[] {
                            o("PROTEGIDO", "Entre na zona com traje.", 0, 1),
                            o("AMOSTRAS", "Colete 5 amostras.", 0, 5),
                            o("RESISTENTE", "Fique 15 min na zona.", 0, 15),
                            o("SAÍDA", "Saia da zona com vida.", 0, 1)},
                    new Side[] {
                            sd(Items.EXPERIENCE_BOTTLE, "4000 XP", "", 0),
                            sd(Items.LEATHER_CHESTPLATE, "TRAJE HAZMAT", "COMPLETO", YELLOW),
                            sd(Items.GOLDEN_APPLE, "ANTIRRADIAÇÃO", "x5", YELLOW),
                            sd(Items.BARREL, "CAIXA", "ÉPICA", YELLOW)},
                    new Reward[] {
                            r(Items.LEATHER_CHESTPLATE, "TRAJE", "HAZMAT"),
                            r(Items.GOLDEN_APPLE, "ANTIRRAD.", "x5"),
                            r(Items.BARREL, "CAIXA", "ÉPICA"),
                            r(Items.COMPASS, "DETECTOR", "RARO"),
                            r(Items.EXPERIENCE_BOTTLE, "XP EXTRA", "+75% (1H)")},
                    day(0, "22:00"), day(0, "23:59"), "GLOBAL", "540", "4H 00M")
    };

    private EventData() {}
}
