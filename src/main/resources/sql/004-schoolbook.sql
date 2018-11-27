CREATE TABLE schoolbook.word_stats
(
    word_id bigint NOT NULL REFERENCES schoolbook.word(id) ON DELETE CASCADE,
    responses integer NOT NULL,
    acks integer NOT NULL,
    total integer,
    CONSTRAINT word_stats_pkey PRIMARY KEY (word_id)
);

INSERT INTO schoolbook.word_stats (word_id,responses,acks,total)
 (SELECT id,0,0,0 FROM schoolbook.word);

UPDATE schoolbook.word_stats SET total = T.nb FROM
(SELECT COUNT(DISTINCT user_id) as nb,word_id FROM schoolbook.word_user_recipient GROUP BY word_id) as T
WHERE T.word_id=word_stats.word_id;

UPDATE schoolbook.word_stats SET responses = T.nb FROM
(SELECT COUNT(DISTINCT owner || student_id) as nb,word_id FROM schoolbook.response GROUP BY word_id) as T
WHERE T.word_id=word_stats.word_id;

UPDATE schoolbook.word_stats SET acks = T.nb FROM
(SELECT COUNT(DISTINCT student_id) as nb,word_id FROM schoolbook.acknowledgment GROUP BY word_id) as T
WHERE T.word_id=word_stats.word_id;

CREATE OR REPLACE FUNCTION schoolbook.word_stat_ids() RETURNS TRIGGER AS $word_stat_ids$
BEGIN
    INSERT INTO schoolbook.word_stats(word_id,responses,acks,total) VALUES (NEW.id,0,0,0);
    RETURN NEW;
END;
$word_stat_ids$ language plpgsql;

CREATE TRIGGER word_stat_ids
    AFTER INSERT ON schoolbook.word
    FOR EACH ROW EXECUTE PROCEDURE schoolbook.word_stat_ids();

CREATE OR REPLACE FUNCTION schoolbook.word_stat_total() RETURNS TRIGGER AS $word_stat_total$
BEGIN
    IF (TG_OP = 'DELETE') THEN
        UPDATE schoolbook.word_stats SET total=total-1 WHERE word_id= OLD.word_id AND total > 0;
        RETURN OLD;
    ELSIF (TG_OP = 'INSERT') THEN
        UPDATE schoolbook.word_stats SET total=total+1 WHERE word_id= NEW.word_id;
        RETURN NEW;
    END IF;
    RETURN NULL;
END;
$word_stat_total$ language plpgsql;

CREATE TRIGGER word_stat_total
    AFTER INSERT OR DELETE ON schoolbook.word_user_recipient
    FOR EACH ROW EXECUTE PROCEDURE schoolbook.word_stat_total();

CREATE OR REPLACE FUNCTION schoolbook.word_stat_response() RETURNS TRIGGER AS $word_stat_response$
BEGIN
    IF (TG_OP = 'DELETE') THEN
        UPDATE schoolbook.word_stats SET responses=responses-1 WHERE word_id= OLD.word_id AND responses > 0;
        RETURN OLD;
    ELSIF (TG_OP = 'INSERT') THEN
        UPDATE schoolbook.word_stats SET responses=responses+1 WHERE word_id= NEW.word_id;
        RETURN NEW;
    END IF;
    RETURN NULL;
END;
$word_stat_response$ language plpgsql;

CREATE TRIGGER word_stat_response
    AFTER INSERT OR DELETE ON schoolbook.response
    FOR EACH ROW EXECUTE PROCEDURE schoolbook.word_stat_response();

CREATE OR REPLACE FUNCTION schoolbook.word_stat_ack() RETURNS TRIGGER AS $word_stat_ack$
BEGIN
    IF (TG_OP = 'DELETE') THEN
        UPDATE schoolbook.word_stats SET acks=acks-1 WHERE word_id= OLD.word_id AND acks > 0;
        RETURN OLD;
    ELSIF (TG_OP = 'INSERT') THEN
        UPDATE schoolbook.word_stats SET acks=T.nb FROM (SELECT COUNT(DISTINCT student_id) as nb,word_id FROM schoolbook.acknowledgment WHERE acknowledgment.word_id=NEW.word_id GROUP BY word_id) as T WHERE T.word_id=word_stats.word_id;
        RETURN NEW;
    END IF;
    RETURN NULL;
END;
$word_stat_ack$ language plpgsql;

CREATE TRIGGER word_stat_ack
    AFTER INSERT OR DELETE ON schoolbook.acknowledgment
    FOR EACH ROW EXECUTE PROCEDURE schoolbook.word_stat_ack();

CREATE INDEX idx_word_sending_date ON schoolbook.word(sending_date DESC);
