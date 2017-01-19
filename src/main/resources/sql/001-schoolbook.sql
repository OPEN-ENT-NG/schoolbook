CREATE SCHEMA schoolbook;

CREATE TABLE schoolbook.scripts (
	filename VARCHAR(255) NOT NULL PRIMARY KEY,
	passed TIMESTAMP NOT NULL DEFAULT NOW()
);

CREATE TABLE schoolbook.users
(
  id character varying(36) NOT NULL,
  user_name character varying(255) NOT NULL,
  CONSTRAINT user_pkey PRIMARY KEY (id)
);

CREATE TABLE schoolbook.word
(
  id BIGSERIAL NOT NULL,
  title character varying(255) NOT NULL,
  text text NOT NULL,
  sending_date timestamp without time zone NOT NULL DEFAULT timezone('utc'::text, now()),
  reply boolean NOT NULL,
  category character varying(20) NOT NULL,
  sending_groups jsonb,
  owner character varying(36) NOT NULL,
  created TIMESTAMP NOT NULL DEFAULT NOW(),
  modified TIMESTAMP NOT NULL DEFAULT NOW(),
  CONSTRAINT word_pkey PRIMARY KEY (id),
  CONSTRAINT schoolbook_owner_fk FOREIGN KEY(owner) REFERENCES schoolbook.users(id) MATCH SIMPLE ON UPDATE NO ACTION ON DELETE NO ACTION
);

CREATE TABLE schoolbook.word_user_recipient
(
  word_id bigint NOT NULL,
  user_id character varying(36) NOT NULL,
  CONSTRAINT word_user_recipient_pk PRIMARY KEY (word_id, user_id),
  CONSTRAINT word_user_recipient_user_id_fk FOREIGN KEY (user_id) REFERENCES schoolbook.users (id) MATCH SIMPLE ON UPDATE NO ACTION ON DELETE SET NULL,
  CONSTRAINT word_user_recipient_word_id_fk FOREIGN KEY (word_id) REFERENCES schoolbook.word (id) MATCH SIMPLE ON UPDATE NO ACTION ON DELETE CASCADE
);

CREATE TABLE schoolbook.acknowledgment
(
  id BIGSERIAL NOT NULL,
  word_id bigint NOT NULL,
  owner character varying(36) NOT NULL,
  student_id character varying(36) NOT NULL,
  created TIMESTAMP NOT NULL DEFAULT timezone('utc'::text, now()),
  modified TIMESTAMP NOT NULL DEFAULT  timezone('utc'::text, now()),
  CONSTRAINT acknowledgment_pkey PRIMARY KEY (id),
  CONSTRAINT acknowledgment_word_id_fk FOREIGN KEY (word_id) REFERENCES schoolbook.word (id) MATCH SIMPLE ON UPDATE NO ACTION ON DELETE CASCADE,
  CONSTRAINT acknowledgment_owner_id_fk FOREIGN KEY (owner) REFERENCES schoolbook.users (id) MATCH SIMPLE ON UPDATE NO ACTION ON DELETE SET NULL,
  CONSTRAINT acknowledgment_student_id_fk FOREIGN KEY (student_id) REFERENCES schoolbook.users (id) MATCH SIMPLE ON UPDATE NO ACTION ON DELETE SET NULL
);

CREATE TABLE schoolbook.response
(
  id BIGSERIAL NOT NULL,
  word_id bigint NOT NULL,
  owner character varying(36) NOT NULL,
  student_id character varying(36) NOT NULL,
  comment text NOT NULL,
  created TIMESTAMP NOT NULL DEFAULT  timezone('utc'::text, now()),
  modified TIMESTAMP NOT NULL DEFAULT timezone('utc'::text, now()),
  CONSTRAINT response_pkey PRIMARY KEY (id),
  CONSTRAINT response_word_id_fk FOREIGN KEY (word_id) REFERENCES schoolbook.word (id) MATCH SIMPLE ON UPDATE NO ACTION ON DELETE CASCADE,
  CONSTRAINT response_owner_id_fk FOREIGN KEY (owner) REFERENCES schoolbook.users (id) MATCH SIMPLE ON UPDATE NO ACTION ON DELETE SET NULL,
  CONSTRAINT response_student_id_fk FOREIGN KEY (student_id) REFERENCES schoolbook.users (id) MATCH SIMPLE ON UPDATE NO ACTION ON DELETE SET NULL
);

CREATE FUNCTION schoolbook.merge_users(key VARCHAR, data VARCHAR) RETURNS VOID AS
$$
BEGIN
    LOOP
        UPDATE schoolbook.users SET user_name = data WHERE id = key;
        IF found THEN
            RETURN;
        END IF;
        BEGIN
            INSERT INTO schoolbook.users(id,user_name) VALUES (key, data);
            RETURN;
        EXCEPTION WHEN unique_violation THEN
        END;
    END LOOP;
END;
$$
LANGUAGE plpgsql;