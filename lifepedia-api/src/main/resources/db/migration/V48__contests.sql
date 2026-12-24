-- Concursos: base de questões do app (cuidada pelos admins) e o que cada pessoa resolve.

create table contest_exams (
    id          uuid primary key,
    board       varchar(40)  not null,
    board_name  varchar(120) not null,
    agency      varchar(40)  not null,
    agency_name varchar(160) not null,
    role        varchar(200) not null,
    year        int          not null,
    name        varchar(200) not null,
    level       varchar(12)  not null default 'SUPERIOR',
    exam_url    varchar(500),
    answers_url varchar(500),
    created_at  timestamptz  not null,
    updated_at  timestamptz  not null,
    constraint uq_contest_exams unique (board, agency, role, year, name)
);

create table contest_questions (
    id              uuid primary key,
    kind            varchar(16)  not null,
    status          varchar(10)  not null,
    origin          varchar(10)  not null,
    exam_id         uuid references contest_exams (id) on delete set null,
    number          int,
    discipline      varchar(80)  not null,
    subjects        text         not null default '[]',
    support_text    text,
    statement       text         not null,
    options         text         not null default '[]',
    answer          varchar(1),
    explanation     text,
    expected_answer text,
    criteria        text         not null default '[]',
    max_points      numeric(5, 2),
    max_lines       int,
    base_difficulty varchar(8)   not null,
    difficulty      varchar(8)   not null,
    difficulty_set  boolean      not null default false,
    style           varchar(40),
    source_note     varchar(200),
    cancelled       boolean      not null default false,
    outdated        boolean      not null default false,
    answers_count   int          not null default 0,
    correct_count   int          not null default 0,
    fingerprint     varchar(64)  not null,
    created_by      uuid references users (id) on delete set null,
    created_at      timestamptz  not null,
    updated_at      timestamptz  not null
);

create unique index uq_contest_questions_exam on contest_questions (exam_id, number) where exam_id is not null and number is not null;
create unique index uq_contest_questions_fingerprint on contest_questions (fingerprint);
create index ix_contest_questions_pick on contest_questions (status, discipline);

create table contest_models (
    id               uuid primary key,
    name             varchar(160) not null,
    board            varchar(40)  not null,
    description      varchar(500),
    duration_minutes int          not null,
    penalty          boolean      not null default false,
    blocks           text         not null,
    essays           int          not null default 0,
    essay_points     numeric(5, 2) not null default 0,
    essay_min        numeric(5, 2),
    min_correct      int,
    position         int          not null default 0,
    created_at       timestamptz  not null,
    updated_at       timestamptz  not null
);

create table contest_settings (
    id                smallint primary key default 1 check (id = 1),
    essay_day_limit   int         not null default 4,
    essay_month_limit int         not null default 20,
    seed_version      int         not null default 0,
    updated_at        timestamptz not null default now()
);

insert into contest_settings (id) values (1);

create table contest_attempts (
    id               uuid primary key,
    user_id          uuid         not null references users (id) on delete cascade,
    model_id         uuid references contest_models (id) on delete set null,
    name             varchar(160) not null,
    duration_minutes int          not null,
    penalty          boolean      not null default false,
    rules            text         not null default '{}',
    started_at       timestamptz  not null,
    finished_at      timestamptz,
    created_at       timestamptz  not null,
    updated_at       timestamptz  not null
);

create index ix_contest_attempts_user on contest_attempts (user_id, started_at);

create table contest_essays (
    id          uuid primary key,
    user_id     uuid          not null references users (id) on delete cascade,
    question_id uuid          not null references contest_questions (id) on delete cascade,
    text        text          not null,
    score       numeric(5, 2) not null,
    max_points  numeric(5, 2) not null,
    feedback    text          not null,
    created_at  timestamptz   not null,
    updated_at  timestamptz   not null
);

create index ix_contest_essays_user on contest_essays (user_id, created_at);

create table contest_attempt_items (
    id          uuid primary key,
    attempt_id  uuid        not null references contest_attempts (id) on delete cascade,
    question_id uuid        not null references contest_questions (id) on delete cascade,
    position    int         not null,
    block       varchar(80) not null,
    answer      varchar(1),
    marked      boolean     not null default false,
    essay_text  text,
    correct     boolean,
    essay_id    uuid references contest_essays (id) on delete set null,
    created_at  timestamptz not null,
    updated_at  timestamptz not null
);

create index ix_contest_attempt_items on contest_attempt_items (attempt_id, position);

create table contest_answers (
    id          uuid primary key,
    user_id     uuid        not null references users (id) on delete cascade,
    question_id uuid        not null references contest_questions (id) on delete cascade,
    attempt_id  uuid references contest_attempts (id) on delete set null,
    answer      varchar(1)  not null,
    correct     boolean     not null,
    created_at  timestamptz not null,
    updated_at  timestamptz not null
);

create index ix_contest_answers_user on contest_answers (user_id, created_at);
create index ix_contest_answers_question on contest_answers (question_id, user_id);

create table contest_reviews (
    id          uuid primary key,
    user_id     uuid        not null references users (id) on delete cascade,
    question_id uuid        not null references contest_questions (id) on delete cascade,
    stage       int         not null default 0,
    due_on      date        not null,
    created_at  timestamptz not null,
    updated_at  timestamptz not null,
    constraint uq_contest_reviews unique (user_id, question_id)
);

create index ix_contest_reviews_due on contest_reviews (user_id, due_on);

create table contest_plans (
    id          uuid primary key,
    user_id     uuid         not null unique references users (id) on delete cascade,
    name        varchar(160) not null,
    model_id    uuid references contest_models (id) on delete set null,
    exam_date   date,
    daily_goal  int          not null,
    disciplines text         not null default '[]',
    tasks_week  date,
    created_at  timestamptz  not null,
    updated_at  timestamptz  not null
);

insert into contest_models (id, name, board, description, duration_minutes, penalty, blocks, essays, essay_points, essay_min,
                            min_correct, position, created_at, updated_at)
values (gen_random_uuid(), 'FGV · TJ-RN · Analista Judiciário TI (Análise de Sistemas)', 'FGV',
        'Como a prova de 2023: 70 questões de A a E e 2 discursivas de Conhecimentos Específicos, em 5 horas. Aprovação com 35 acertos, 15 nos específicos e 15 de 30 pontos nas discursivas.',
        300, false,
        '[{"label":"Língua Portuguesa","disciplines":["Língua Portuguesa"],"count":20,"minCorrect":null},'
            || '{"label":"Direito Constitucional e Administrativo","disciplines":["Direito Constitucional","Direito Administrativo","Legislação"],"count":10,"minCorrect":null},'
            || '{"label":"Legislação Específica","disciplines":["Legislação do TJ-RN","Legislação"],"count":10,"minCorrect":null},'
            || '{"label":"Conhecimentos Específicos","disciplines":["Engenharia de Software","Desenvolvimento de Sistemas","Banco de Dados","Estrutura de Dados e Algoritmos","Segurança da Informação","Governança e Gestão de TI","Computação em Nuvem e DevOps","Ciência de Dados e Inteligência Artificial"],"count":30,"minCorrect":15}]',
        2, 15, 15, 35, 0, now(), now()),
       (gen_random_uuid(), 'FGV · Tribunal TI · treino de específicos', 'FGV',
        'Treino curto no estilo FGV: 20 questões de Conhecimentos Específicos e 1 discursiva, em 1 hora e meia.',
        90, false,
        '[{"label":"Conhecimentos Específicos","disciplines":["Engenharia de Software","Desenvolvimento de Sistemas","Banco de Dados","Estrutura de Dados e Algoritmos","Segurança da Informação","Governança e Gestão de TI","Computação em Nuvem e DevOps","Ciência de Dados e Inteligência Artificial"],"count":20,"minCorrect":null}]',
        1, 15, null, null, 1, now(), now());
