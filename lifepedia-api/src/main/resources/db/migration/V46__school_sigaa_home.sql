-- Tela inicial do SIGAA: orientador e índices oficiais no vínculo, novidades da turma na matéria, atividade entregue.
ALTER TABLE school_enrollments ADD COLUMN advisor VARCHAR(160);
ALTER TABLE school_enrollments ADD COLUMN official TEXT CHECK (length(official) <= 2000);

ALTER TABLE school_courses ADD COLUMN news TEXT NOT NULL DEFAULT '[]' CHECK (length(news) <= 8000);

ALTER TABLE school_assessments ADD COLUMN done_at TIMESTAMP WITH TIME ZONE;
ALTER TABLE school_assessments ADD COLUMN from_sigaa BOOLEAN NOT NULL DEFAULT FALSE;

CREATE INDEX idx_school_assessments_user ON school_assessments (user_id, due_date);
