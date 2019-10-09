ALTER TABLE schoolbook.acknowledgment DROP CONSTRAINT acknowledgment_word_id_fk;
ALTER TABLE schoolbook.acknowledgment ADD CONSTRAINT acknowledgment_word_id_fk FOREIGN KEY (word_id) REFERENCES schoolbook.word (id) MATCH SIMPLE ON UPDATE CASCADE ON DELETE CASCADE;

ALTER TABLE schoolbook.response DROP CONSTRAINT response_word_id_fk;
ALTER TABLE schoolbook.response ADD CONSTRAINT response_word_id_fk FOREIGN KEY (word_id) REFERENCES schoolbook.word (id) MATCH SIMPLE ON UPDATE CASCADE ON DELETE CASCADE;

ALTER TABLE schoolbook.word_stats DROP CONSTRAINT word_stats_word_id_fkey;
ALTER TABLE schoolbook.word_stats ADD CONSTRAINT word_stats_word_id_fkey FOREIGN KEY (word_id) REFERENCES schoolbook.word(id) ON UPDATE CASCADE ON DELETE CASCADE;

ALTER TABLE schoolbook.word_user_recipient DROP CONSTRAINT word_user_recipient_word_id_fk;
ALTER TABLE schoolbook.word_user_recipient ADD CONSTRAINT word_user_recipient_word_id_fk FOREIGN KEY (word_id) REFERENCES schoolbook.word (id) MATCH SIMPLE ON UPDATE CASCADE ON DELETE CASCADE;

ALTER TABLE schoolbook.users ALTER COLUMN user_name DROP NOT NULL;