package com.lifepedia.api.finance.category;

import com.lifepedia.api.finance.EntryType;

import java.util.List;

/** Categorias de todo usuário novo, nas cores da paleta categórica do web (a migration V3 tem os mesmos nomes, com as cores antigas). */
public final class DefaultCategories {

    public record DefaultCategory(String name, EntryType type, String color) {
    }

    public static final List<DefaultCategory> ALL = List.of(
            new DefaultCategory("Moradia", EntryType.EXPENSE, "#3b82f6"),
            new DefaultCategory("Contas da casa", EntryType.EXPENSE, "#3b82f6"),
            new DefaultCategory("Alimentação", EntryType.EXPENSE, "#ea580c"),
            new DefaultCategory("Transporte", EntryType.EXPENSE, "#ca8a04"),
            new DefaultCategory("Saúde", EntryType.EXPENSE, "#0d9488"),
            new DefaultCategory("Educação", EntryType.EXPENSE, "#ea580c"),
            new DefaultCategory("Lazer", EntryType.EXPENSE, "#ec4899"),
            new DefaultCategory("Assinaturas", EntryType.EXPENSE, "#ec4899"),
            new DefaultCategory("Compras", EntryType.EXPENSE, "#ca8a04"),
            new DefaultCategory("Impostos e taxas", EntryType.EXPENSE, "#71717a"),
            new DefaultCategory("Dívidas e parcelas", EntryType.EXPENSE, "#71717a"),
            new DefaultCategory("Presentes", EntryType.EXPENSE, "#ec4899"),
            new DefaultCategory("Outros", EntryType.EXPENSE, "#71717a"),
            new DefaultCategory("Salário", EntryType.INCOME, "#3b82f6"),
            new DefaultCategory("Freelance / extra", EntryType.INCOME, "#0d9488"),
            new DefaultCategory("Investimentos", EntryType.INCOME, "#0d9488"),
            new DefaultCategory("Benefícios", EntryType.INCOME, "#ca8a04"),
            new DefaultCategory("Presentes", EntryType.INCOME, "#ec4899"),
            new DefaultCategory("Outros", EntryType.INCOME, "#71717a"));

    private DefaultCategories() {
    }
}
