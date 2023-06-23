CREATE INDEX IF NOT EXISTS response_wordid_studentid ON schoolbook.response USING btree (word_id, student_id);

CREATE INDEX IF NOT EXISTS acknowledgment_wordid_studentid ON schoolbook.acknowledgment USING btree (word_id, student_id);