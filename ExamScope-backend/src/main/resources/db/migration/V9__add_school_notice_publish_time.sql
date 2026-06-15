ALTER TABLE school_notice
  ADD COLUMN publish_time DATETIME NULL AFTER content,
  ADD KEY idx_school_notice_publish_time (publish_time);

UPDATE school_notice
SET publish_time = COALESCE(update_time, create_time)
WHERE publish_time IS NULL;
