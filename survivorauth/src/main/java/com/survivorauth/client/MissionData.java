package com.survivorauth.client;

import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;

/**
 * Páginas (abas DIÁRIAS / SEMANAIS / DESAFIOS / HISTÓRIA) da janela do cartão "Central de Missões".
 * Conteúdo demonstrativo: troque textos e números aqui para mudar o que aparece em cada aba.
 *
 * image: 0 = card_events, 1 = card_missions, 2 = card_shop, 3 = card_season, 4 = card_server.
 * Uma missão com cur >= max conta como concluída (libera o botão RESGATAR RECOMPENSAS da aba).
 */
final class MissionData {
    record Mission(Item icon, String title, String desc, int cur, int max, Item rewardIcon, String rewardText, boolean box) {}

    record Page(String tab, String featTitle, String featDesc, int image, EventData.Reward[] main, Mission[] missions,
                String done, int percent, String nextName, int nextCur, int nextMax) {}

    private static Mission m(Item i, String t, String d, int cur, int max, String reward) {
        return new Mission(i, t, d, cur, max, Items.EXPERIENCE_BOTTLE, reward, false);
    }

    private static Mission box(Item i, String t, String d, int cur, int max, String reward) {
        return new Mission(i, t, d, cur, max, Items.BARREL, reward, true);
    }

    private static EventData.Reward r(Item i, String a, String b) {
        return new EventData.Reward(i, a, b);
    }

    static final Page[] ALL = {
            new Page("DIÁRIAS", "SOBREVIVÊNCIA EXTREMA",
                    "Sobreviva em áreas de alto risco e prove que você tem o que é preciso para continuar vivo.", 1,
                    new EventData.Reward[] {
                            r(Items.CHEST, "MOCHILA", "MILITAR"),
                            r(Items.CROSSBOW, "SKIN EXCLUSIVA", "RIFLE"),
                            r(Items.EXPERIENCE_BOTTLE, "5.000 XP", "")},
                    new Mission[] {
                            m(Items.SKELETON_SKULL, "SAQUEADOR", "Saquear 10 caixas de suprimentos.", 7, 10, "1000 XP"),
                            m(Items.BOW, "CAÇADOR", "Eliminar 15 jogadores.", 8, 15, "1500 XP"),
                            m(Items.WATER_BUCKET, "SOBREVIVENTE", "Sobreviva por 45 minutos no total.", 32, 45, "1500 XP"),
                            m(Items.GOLDEN_APPLE, "MÉDICO DE CAMPO", "Curar 5 jogadores.", 2, 5, "800 XP"),
                            box(Items.COMPASS, "EXPLORADOR", "Visite 5 locais diferentes no mapa.", 3, 5, "CAIXA ÉPICA")},
                    "24", 48, "CAIXA LENDÁRIA", 2400, 5000),

            new Page("SEMANAIS", "CAÇADA SEMANAL",
                    "Elimine ameaças em toda a região e reivindique o topo do ranking da semana.", 3,
                    new EventData.Reward[] {
                            r(Items.IRON_SWORD, "ARMA", "SEMANAL"),
                            r(Items.BARREL, "CAIXA", "RARA"),
                            r(Items.EXPERIENCE_BOTTLE, "12.000 XP", "")},
                    new Mission[] {
                            m(Items.IRON_SWORD, "EXTERMINADOR", "Eliminar 100 zumbis.", 100, 100, "3000 XP"),
                            m(Items.CHEST, "SAQUEADOR DE ELITE", "Saquear 5 caixas militares.", 2, 5, "2500 XP"),
                            m(Items.COMPASS, "VIAJANTE", "Percorrer 25 km a pé.", 12, 25, "2000 XP"),
                            m(Items.IRON_PICKAXE, "COLETOR", "Coletar 200 materiais.", 140, 200, "2000 XP"),
                            box(Items.BOW, "LÍDER", "Vencer 10 combates em equipe.", 4, 10, "CAIXA RARA")},
                    "6", 62, "CAIXA ÉPICA", 3100, 4000),

            new Page("DESAFIOS", "DESAFIO SEM BAIXAS",
                    "Complete o desafio sem morrer e mostre quem manda no apocalipse.", 4,
                    new EventData.Reward[] {
                            r(Items.LEATHER_HELMET, "SKIN", "LENDÁRIA"),
                            r(Items.ENDER_CHEST, "CAIXA", "LENDÁRIA"),
                            r(Items.EXPERIENCE_BOTTLE, "25.000 XP", "")},
                    new Mission[] {
                            m(Items.SPYGLASS, "FANTASMA", "Ficar 30 min sem ser visto.", 12, 30, "4000 XP"),
                            m(Items.ARROW, "ATIRADOR", "Acertar 50 tiros na cabeça.", 21, 50, "4000 XP"),
                            m(Items.CLOCK, "NOITES SEGUIDAS", "Sobreviver 3 noites seguidas.", 1, 3, "5000 XP"),
                            m(Items.CRAFTING_TABLE, "MESTRE DA SUCATA", "Fabricar 10 itens.", 4, 10, "3000 XP"),
                            box(Items.GOLDEN_APPLE, "LENDA", "Chegar à patente Sargento.", 0, 1, "CAIXA LENDÁRIA")},
                    "3", 27, "ARMA LENDÁRIA", 1200, 8000),

            new Page("HISTÓRIA", "CAPÍTULO 1: O COLAPSO",
                    "Descubra o que aconteceu com a cidade e siga o rastro dos sobreviventes.", 0,
                    new EventData.Reward[] {
                            r(Items.CHEST, "MOCHILA", "DO CAPÍTULO"),
                            r(Items.COMPASS, "MAPA", "ANTIGO"),
                            r(Items.EXPERIENCE_BOTTLE, "8.000 XP", "")},
                    new Mission[] {
                            m(Items.CHEST, "PRIMEIRO ABRIGO", "Encontre um abrigo seguro.", 1, 1, "500 XP"),
                            m(Items.GOLDEN_APPLE, "PRIMEIROS SOCORROS", "Faça seu primeiro curativo.", 1, 1, "500 XP"),
                            m(Items.COMPASS, "RASTRO", "Siga 3 pistas de sobreviventes.", 2, 3, "1000 XP"),
                            m(Items.SKELETON_SKULL, "A HORDA", "Sobreviva à primeira horda.", 0, 1, "2000 XP"),
                            box(Items.CLOCK, "O AMANHECER", "Termine o capítulo 1.", 0, 1, "CAIXA ÉPICA")},
                    "2", 40, "MOCHILA DO CAPÍTULO", 800, 2000)
    };

    private MissionData() {}
}
