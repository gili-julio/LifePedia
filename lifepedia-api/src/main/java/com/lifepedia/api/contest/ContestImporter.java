package com.lifepedia.api.contest;

import com.lifepedia.api.contest.ContestDtos.Criterion;
import com.lifepedia.api.contest.ContestDtos.ImportResult;
import com.lifepedia.api.contest.ContestDtos.OptionItem;
import com.lifepedia.api.contest.ContestQuestion.Difficulty;
import com.lifepedia.api.contest.ContestQuestion.Kind;
import com.lifepedia.api.contest.ContestQuestion.Origin;
import com.lifepedia.api.contest.ContestQuestion.Status;
import com.lifepedia.api.search.SearchText;
import org.springframework.stereotype.Component;
import tools.jackson.databind.JsonNode;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.net.URI;
import java.net.URISyntaxException;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.HexFormat;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

/** Lê o JSON no formato do TechConcursos (também o que a IA gera) e grava na base sem repetir questão. */
@Component
public class ContestImporter {

    static final int MAX_WARNINGS = 50;
    private static final int MAX_TEXT = 20_000;

    private final ContestQuestionRepository questions;
    private final ContestExamRepository exams;
    private final ContestViews views;

    public ContestImporter(ContestQuestionRepository questions, ContestExamRepository exams, ContestViews views) {
        this.questions = questions;
        this.exams = exams;
        this.views = views;
    }

    record ExamInfo(String board, String boardName, String agency, String agencyName, String role, int year, String name,
                    String level, String examUrl, String answersUrl) {

        String key() {
            return board + "|" + agency + "|" + role + "|" + year + "|" + name;
        }
    }

    /** Questão lida; {@code difficulty} nula = não veio no arquivo. */
    record Parsed(ExamInfo exam, Integer number, Kind kind, String discipline, List<String> subjects, String supportText,
                  String statement, List<OptionItem> options, String answer, String explanation, String expectedAnswer,
                  List<Criterion> criteria, BigDecimal maxPoints, Integer maxLines, Difficulty difficulty, boolean cancelled,
                  boolean outdated, String sourceNote, Origin origin, String style) {
    }

    /** Lê um arquivo; questão inválida vira aviso e fica de fora. */
    List<Parsed> parse(JsonNode file, Origin fallback, List<String> warnings) {
        List<Parsed> list = new ArrayList<>();
        if (file == null || !file.isObject()) {
            warn(warnings, "Arquivo que não é um objeto JSON ficou de fora.");
            return list;
        }
        ExamInfo exam = exam(file.path("prova"), warnings);
        String source = text(file, "fonte", 200);
        String style = text(file, "estilo", 40);
        Origin origin = exam != null ? Origin.EXAM : origin(text(file, "origem", 20), fallback);
        int index = 0;
        for (JsonNode item : file.path("questoes")) {
            index++;
            String where = (exam != null ? exam.agency() + " " + exam.year() + " " : "") + "questão " + index;
            try {
                list.add(question(item, exam, origin, source, style));
            } catch (IllegalArgumentException e) {
                warn(warnings, where + ": " + e.getMessage());
            }
        }
        if (list.isEmpty()) warn(warnings, "Arquivo sem questões válidas.");
        return list;
    }

    /** Grava (ou só conta, com {@code dryRun}): prova pela banca/órgão/cargo/ano/nome, questão pelo número na prova ou pelo texto. */
    ImportResult apply(List<Parsed> items, Status status, UUID actor, boolean dryRun, List<String> warnings) {
        Map<String, UUID> examIds = new HashMap<>();
        Set<String> seen = new HashSet<>();
        int repeated = 0;
        int created = 0;
        int updated = 0;
        int skipped = 0;
        int newExams = 0;
        for (Parsed p : items) {
            UUID examId = null;
            if (p.exam() != null) {
                String key = p.exam().key();
                if (!examIds.containsKey(key)) {
                    Optional<ContestExam> found = exams.findByBoardAndAgencyAndRoleAndYearAndName(p.exam().board(), p.exam().agency(),
                            p.exam().role(), p.exam().year(), p.exam().name());
                    if (found.isEmpty()) newExams++;
                    ContestExam exam = found.orElseGet(() -> new ContestExam(p.exam().board(), p.exam().agency(), p.exam().role(),
                            p.exam().year(), p.exam().name()));
                    exam.setDetails(p.exam().boardName(), p.exam().agencyName(), p.exam().level(), p.exam().examUrl(),
                            p.exam().answersUrl());
                    examIds.put(key, dryRun ? exam.getId() : exams.save(exam).getId());
                }
                examId = examIds.get(key);
            }
            String fingerprint = fingerprint(p.supportText(), p.statement(), p.options());
            if (!seen.add(fingerprint)) {
                skipped++;
                repeated++;
                continue;
            }
            ContestQuestion question = examId != null && p.number() != null
                    ? questions.findByExamIdAndNumber(examId, p.number()).orElse(null) : null;
            Optional<ContestQuestion> same = questions.findByFingerprint(fingerprint);
            if (question == null && same.isPresent()) {
                ContestQuestion other = same.get();
                boolean otherSource = examId != null ? !examId.equals(other.getExamId()) : other.getExamId() != null;
                if (otherSource) {
                    skipped++;
                    continue;
                }
                question = other;
            } else if (question != null && same.isPresent() && !same.get().getId().equals(question.getId())) {
                skipped++;
                warn(warnings, "Questão " + p.number() + " igual a outra já cadastrada ficou como estava.");
                continue;
            }
            boolean isNew = question == null;
            if (isNew) {
                created++;
                question = new ContestQuestion(p.origin(), status, actor);
            } else {
                updated++;
            }
            if (dryRun) continue;
            fill(question, p, examId, fingerprint);
            if (isNew || p.difficulty() != null) {
                question.setBaseDifficulty(p.difficulty() == null ? Difficulty.MEDIUM : p.difficulty(), p.difficulty() != null);
            }
            questions.save(question);
        }
        if (repeated > 0) {
            warn(warnings, repeated == 1 ? "1 questão repetida nos arquivos entrou uma vez só."
                    : repeated + " questões repetidas nos arquivos entraram uma vez só.");
        }
        return new ImportResult(created, updated, skipped, newExams, List.copyOf(warnings));
    }

    void fill(ContestQuestion q, Parsed p, UUID examId, String fingerprint) {
        q.setContent(p.kind(), p.discipline(), views.write(p.subjects()), p.supportText(), p.statement(), views.write(p.options()),
                p.answer(), p.explanation());
        q.setEssay(p.expectedAnswer(), views.write(p.criteria()), p.maxPoints(), p.maxLines());
        q.setSource(examId, p.number(), p.style(), p.sourceNote());
        q.setFlags(p.cancelled(), p.outdated());
        q.setFingerprint(fingerprint);
    }

    /** Mesmo texto (sem acento, maiúsculas e espaços) = mesma questão. */
    static String fingerprint(String supportText, String statement, List<OptionItem> options) {
        StringBuilder text = new StringBuilder();
        text.append(SearchText.normalize(supportText == null ? "" : supportText)).append('|');
        text.append(SearchText.normalize(statement));
        for (OptionItem o : options) text.append('|').append(o.letter()).append(SearchText.normalize(o.text()));
        try {
            byte[] hash = MessageDigest.getInstance("SHA-256").digest(text.toString().getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(hash);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }

    private Parsed question(JsonNode item, ExamInfo exam, Origin origin, String source, String style) {
        Kind kind = kind(text(item, "tipo", 30));
        String discipline = required(text(item, "disciplina", 80), "sem disciplina");
        String statement = required(text(item, "enunciado", MAX_TEXT), "sem enunciado");
        Integer number = item.path("numero").isNumber() ? item.path("numero").asInt() : null;
        if (exam != null && number == null) throw new IllegalArgumentException("sem número na prova");
        List<String> subjects = new ArrayList<>();
        for (JsonNode s : item.path("assuntos")) {
            String value = s.isString() ? clip(s.asString().trim(), 120) : null;
            if (value != null && !value.isEmpty() && !subjects.contains(value) && subjects.size() < 10) subjects.add(value);
        }
        List<OptionItem> options = new ArrayList<>();
        String answer = text(item, "gabarito", 2);
        answer = answer == null ? null : answer.toUpperCase(Locale.ROOT);
        boolean cancelled = item.path("anulada").asBoolean(false) || "X".equals(answer);
        List<Criterion> criteria = new ArrayList<>();
        BigDecimal maxPoints = null;
        Integer maxLines = null;
        String expected = null;
        switch (kind) {
            case MULTIPLE_CHOICE -> {
                for (JsonNode o : item.path("alternativas")) {
                    String letter = text(o, "letra", 1);
                    String body = text(o, "texto", 4000);
                    if (letter == null || body == null || !letter.toUpperCase(Locale.ROOT).matches("[A-E]")) continue;
                    String upper = letter.toUpperCase(Locale.ROOT);
                    if (options.stream().noneMatch(x -> x.letter().equals(upper))) options.add(new OptionItem(upper, body));
                }
                if (options.size() < 2) throw new IllegalArgumentException("menos de 2 alternativas");
                String key = answer;
                if (cancelled) answer = "X";
                else if (key == null || options.stream().noneMatch(o -> o.letter().equals(key))) {
                    throw new IllegalArgumentException("gabarito fora das alternativas");
                }
            }
            case TRUE_FALSE -> {
                if (cancelled) answer = "X";
                else if (!"C".equals(answer) && !"E".equals(answer)) throw new IllegalArgumentException("gabarito deve ser C ou E");
            }
            case ESSAY -> {
                answer = null;
                cancelled = item.path("anulada").asBoolean(false);
                expected = required(text(item, "padraoResposta", MAX_TEXT), "discursiva sem padrão de resposta");
                for (JsonNode c : item.path("criterios")) {
                    String name = text(c, "nome", 200);
                    BigDecimal points = decimal(c.path("pontos"));
                    if (name != null && points != null && points.signum() > 0 && criteria.size() < 10)
                            criteria.add(new Criterion(name, points));
                }
                BigDecimal sum = criteria.stream().map(Criterion::points).reduce(BigDecimal.ZERO, BigDecimal::add);
                maxPoints = decimal(item.path("pontos"));
                if (maxPoints == null || maxPoints.signum() <= 0) maxPoints = sum.signum() > 0 ? sum : BigDecimal.TEN;
                if (criteria.isEmpty()) criteria.add(new Criterion("Conteúdo e domínio do tema", maxPoints));
                int lines = item.path("linhas").asInt(30);
                maxLines = Math.max(5, Math.min(200, lines));
            }
            default -> throw new IllegalArgumentException("tipo desconhecido");
        }
        return new Parsed(exam, number, kind, discipline, subjects, text(item, "textoAssociado", MAX_TEXT), statement, options, answer,
                text(item, "explicacao", MAX_TEXT), expected, criteria, maxPoints, maxLines, difficulty(text(item, "dificuldade", 12)),
                cancelled, item.path("desatualizada").asBoolean(false), source, origin, style);
    }

    private static ExamInfo exam(JsonNode node, List<String> warnings) {
        if (node.isMissingNode() || node.isNull()) return null;
        String board = text(node.path("banca"), "sigla", 40);
        String agency = text(node.path("orgao"), "sigla", 40);
        String role = text(node, "cargo", 200);
        String name = text(node, "nome", 200);
        int year = node.path("ano").asInt(0);
        if (board == null || agency == null || role == null || name == null || year < 1990 || year > 2100) {
            warn(warnings, "Prova sem banca, órgão, cargo, nome ou ano: as questões entram como inéditas.");
            return null;
        }
        String boardName = text(node.path("banca"), "nome", 120);
        String agencyName = text(node.path("orgao"), "nome", 160);
        String level = text(node, "escolaridade", 12);
        return new ExamInfo(board, boardName == null ? board : boardName, agency, agencyName == null ? agency : agencyName, role, year,
                name, level == null ? "SUPERIOR" : level, url(text(node, "urlProva", 500)), url(text(node, "urlGabarito", 500)));
    }

    private static Kind kind(String value) {
        if (value == null) throw new IllegalArgumentException("sem tipo");
        return switch (value.toUpperCase(Locale.ROOT)) {
            case "CERTO_ERRADO", "TRUE_FALSE" -> Kind.TRUE_FALSE;
            case "MULTIPLA_ESCOLHA", "MULTIPLE_CHOICE" -> Kind.MULTIPLE_CHOICE;
            case "DISCURSIVA", "ESSAY" -> Kind.ESSAY;
            default -> throw new IllegalArgumentException("tipo desconhecido");
        };
    }

    private static Origin origin(String value, Origin fallback) {
        if (value == null) return fallback;
        return switch (value.toUpperCase(Locale.ROOT)) {
            case "GERADA", "GENERATED" -> Origin.GENERATED;
            case "INEDITA", "INÉDITA", "ORIGINAL" -> Origin.ORIGINAL;
            default -> fallback;
        };
    }

    static Difficulty difficulty(String value) {
        if (value == null) return null;
        return switch (SearchText.normalize(value).toUpperCase(Locale.ROOT)) {
            case "FACIL", "EASY" -> Difficulty.EASY;
            case "MEDIA", "MEDIO", "MEDIUM" -> Difficulty.MEDIUM;
            case "DIFICIL", "HARD" -> Difficulty.HARD;
            default -> null;
        };
    }

    /** Link da prova/gabarito: só {@code http(s)} com host; o resto é descartado (o front também só abre http(s)). */
    private static String url(String value) {
        if (value == null || !value.matches("(?i)https?://\\S+")) return null;
        try {
            URI uri = new URI(value);
            String scheme = uri.getScheme() == null ? "" : uri.getScheme().toLowerCase(Locale.ROOT);
            boolean web = scheme.equals("http") || scheme.equals("https");
            return web && uri.getHost() != null && !uri.getHost().isBlank() && uri.getUserInfo() == null ? value : null;
        } catch (URISyntaxException e) {
            return null;
        }
    }

    private static BigDecimal decimal(JsonNode node) {
        if (!node.isNumber()) return null;
        BigDecimal value = node.decimalValue();
        return value.signum() < 0 || value.compareTo(BigDecimal.valueOf(100)) > 0 ? null : value.setScale(2, RoundingMode.HALF_UP);
    }

    static String text(JsonNode node, String field, int max) {
        JsonNode value = node.path(field);
        if (!value.isString()) return null;
        String text = value.asString().trim();
        return text.isEmpty() ? null : clip(text, max);
    }

    private static String clip(String text, int max) {
        return text.length() <= max ? text : text.substring(0, max);
    }

    private static String required(String value, String message) {
        if (value == null) throw new IllegalArgumentException(message);
        return value;
    }

    static void warn(List<String> warnings, String message) {
        if (warnings.size() < MAX_WARNINGS) warnings.add(message);
    }
}
