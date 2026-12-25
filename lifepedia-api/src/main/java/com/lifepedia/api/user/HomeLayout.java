package com.lifepedia.api.user;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Cartões do Início da pessoa: {@code order} com todos os cartões (os que faltam no que foi salvo vão para o fim, na ordem
 * padrão) e {@code hidden} os que ela escondeu. {@code custom} = mexeu na ordem ou escondeu algum.
 */
public record HomeLayout(List<HomeCard> order, List<HomeCard> hidden, boolean custom) {

    private static final List<HomeCard> DEFAULT = List.of(HomeCard.values());

    /** Lê o que está gravado na conta (nome desconhecido, de versão antiga, é ignorado). */
    static HomeLayout of(String order, String hidden) {
        List<HomeCard> saved = parse(order);
        Set<HomeCard> off = EnumSet.noneOf(HomeCard.class);
        off.addAll(parse(hidden));
        List<HomeCard> full = complete(saved);
        return new HomeLayout(full, DEFAULT.stream().filter(off::contains).toList(), !full.equals(DEFAULT) || !off.isEmpty());
    }

    /** Ordem para gravar: vazia quando é a padrão (quem nunca mexeu ganha cartão novo no lugar dele). */
    static String orderValue(List<HomeCard> order) {
        List<HomeCard> full = complete(order);
        return full.equals(DEFAULT) ? "" : join(full);
    }

    static String hiddenValue(Collection<HomeCard> hidden) {
        return join(DEFAULT.stream().filter(hidden::contains).toList());
    }

    /** Os enviados na ordem (sem repetir) e, no fim, os que faltam na ordem padrão. */
    static List<HomeCard> complete(List<HomeCard> saved) {
        List<HomeCard> result = new ArrayList<>(saved.stream().distinct().toList());
        DEFAULT.stream().filter(card -> !result.contains(card)).forEach(result::add);
        return List.copyOf(result);
    }

    private static List<HomeCard> parse(String value) {
        if (value == null || value.isBlank()) return List.of();
        List<HomeCard> result = new ArrayList<>();
        for (String name : value.split(",")) {
            Arrays.stream(HomeCard.values()).filter(c -> c.name().equals(name)).findFirst().ifPresent(result::add);
        }
        return result;
    }

    private static String join(List<HomeCard> cards) {
        return cards.stream().map(Enum::name).collect(Collectors.joining(","));
    }
}
