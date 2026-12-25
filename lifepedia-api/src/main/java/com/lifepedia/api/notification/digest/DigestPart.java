package com.lifepedia.api.notification.digest;

import com.lifepedia.api.user.AppModule;

import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * O que uma fonte põe no resumo de uma pessoa.
 *
 * @param count    itens (soma no total do resumo)
 * @param modules  módulos citados no texto do resumo
 * @param ids      o que entrou (a fonte usa no {@link DigestSource#attach}; vazio nas partes calculadas na hora)
 * @param sections itens por parte (texto do push: "3 tarefas, 2 contas vencendo"); vazio nos avisos guardados
 */
public record DigestPart(int count, Set<AppModule> modules, List<UUID> ids, Map<DigestSection, Integer> sections) {
}
