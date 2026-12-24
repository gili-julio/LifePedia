ALTER TABLE school_enrollments ADD COLUMN sigaa_read_at TIMESTAMP WITH TIME ZONE;
ALTER TABLE school_enrollments ADD COLUMN official_history TEXT NOT NULL DEFAULT '[]' CHECK (length(official_history) <= 20000);
ALTER TABLE school_courses ADD COLUMN news_unread BOOLEAN NOT NULL DEFAULT FALSE;

UPDATE school_enrollments
SET official_history = json_build_array(json_build_object(
        'readOn', official::json -> 'readOn',
        'indices', official::json -> 'indices',
        'percent', official::json -> 'percent'))::text
WHERE official IS NOT NULL;
