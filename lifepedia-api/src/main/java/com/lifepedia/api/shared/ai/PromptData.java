package com.lifepedia.api.shared.ai;

import java.security.SecureRandom;
import java.util.HexFormat;
import java.util.regex.Pattern;

/**
 * Texto de fora (da pessoa, de outro serviço) dentro do prompt: entre marcadores com sufixo aleatório por chamada, que o texto
 * não consegue adivinhar para "fechar" o bloco, e com qualquer marcador parecido neutralizado.
 */
public final class PromptData {

    private static final SecureRandom RANDOM = new SecureRandom();

    private final String open;
    private final String close;
    private final String text;

    private PromptData(String name, String text) {
        byte[] bytes = new byte[6];
        RANDOM.nextBytes(bytes);
        String tag = name + "-" + HexFormat.of().formatHex(bytes);
        this.open = "<" + tag + ">";
        this.close = "</" + tag + ">";
        this.text = neutralize(name, text == null ? "" : text);
    }

    /** @param name nome do marcador (letras minúsculas), ex.: {@code resposta} */
    public static PromptData of(String name, String text) {
        return new PromptData(name, text);
    }

    public String open() {
        return open;
    }

    public String close() {
        return close;
    }

    /** O bloco inteiro: marcador de abertura, texto e marcador de fechamento, cada um numa linha. */
    public String block() {
        return open + "\n" + text + "\n" + close;
    }

    /** Troca {@code <nome} e {@code </nome} (com espaços, maiúsculas) no texto por um sinal parecido que não abre marcador. */
    static String neutralize(String name, String text) {
        Pattern tag = Pattern.compile("<(\\s*/?\\s*" + Pattern.quote(name) + ")", Pattern.CASE_INSENSITIVE);
        return tag.matcher(text).replaceAll("‹$1");
    }
}
