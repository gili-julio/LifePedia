package com.lifepedia.api.contest;

import com.lifepedia.api.contest.ContestDtos.OptionItem;
import com.lifepedia.api.contest.ContestImporter.Parsed;
import com.lifepedia.api.contest.ContestQuestion.Origin;
import com.lifepedia.api.contest.ContestQuestion.Status;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.core.io.ClassPathResource;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.json.JsonMapper;

import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.List;

/** Questões que vêm com o app (discursivas geradas pelo LifePedia): entram uma vez por versão, só as que faltam. */
@Component
public class ContestSeeder {

    static final int SEED_VERSION = 1;
    private static final String[] FILES = {"contests/discursivas-lifepedia.json"};
    private static final Logger log = LoggerFactory.getLogger(ContestSeeder.class);

    private final ContestImporter importer;
    private final ContestQuestionRepository questions;
    private final JdbcClient jdbc;
    private final JsonMapper json;

    public ContestSeeder(ContestImporter importer, ContestQuestionRepository questions, JdbcClient jdbc, JsonMapper json) {
        this.importer = importer;
        this.questions = questions;
        this.jdbc = jdbc;
        this.json = json;
    }

    @EventListener(ApplicationReadyEvent.class)
    @Transactional
    public void seed() {
        Integer version = jdbc.sql("select seed_version from contest_settings where id = 1 for update").query(Integer.class).optional()
                .orElse(SEED_VERSION);
        if (version >= SEED_VERSION) return;
        List<String> warnings = new ArrayList<>();
        List<Parsed> missing = new ArrayList<>();
        for (String file : FILES) {
            try (InputStream in = new ClassPathResource(file).getInputStream()) {
                for (Parsed p : importer.parse(json.readTree(in), Origin.GENERATED, warnings)) {
                    List<OptionItem> options = p.options();
                    if (questions.findByFingerprint(ContestImporter.fingerprint(p.supportText(), p.statement(), options)).isEmpty()) {
                        missing.add(p);
                    }
                }
            } catch (IOException e) {
                log.warn("Questões do app não lidas: {}", file);
            }
        }
        importer.apply(missing, Status.PUBLISHED, null, false, warnings);
        jdbc.sql("update contest_settings set seed_version = :v where id = 1").param("v", SEED_VERSION).update();
        log.info("Concursos: {} questões do app adicionadas.", missing.size());
    }
}
