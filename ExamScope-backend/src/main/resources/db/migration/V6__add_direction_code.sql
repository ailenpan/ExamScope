ALTER TABLE major_research_direction
  ADD COLUMN direction_code VARCHAR(10) DEFAULT '00' AFTER year;

UPDATE major_research_direction
SET direction_code = CASE
  WHEN sort_order IS NULL THEN '00'
  WHEN sort_order BETWEEN 0 AND 99 THEN LPAD(CAST(sort_order AS CHAR), 2, '0')
  ELSE CAST(sort_order AS CHAR)
END;
