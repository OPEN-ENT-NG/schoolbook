CREATE TABLE schoolbook.groups (
	id VARCHAR(36) NOT NULL PRIMARY KEY,
	name VARCHAR(255)
);

CREATE TABLE schoolbook.members (
	id VARCHAR(36) NOT NULL PRIMARY KEY,
	user_id VARCHAR(36),
	group_id VARCHAR(36),
	CONSTRAINT user_fk FOREIGN KEY(user_id) REFERENCES schoolbook.users(id) ON UPDATE CASCADE ON DELETE CASCADE,
	CONSTRAINT group_fk FOREIGN KEY(group_id) REFERENCES schoolbook.groups(id) ON UPDATE CASCADE ON DELETE CASCADE
);

CREATE TABLE schoolbook.word_shares (
	member_id VARCHAR(36) NOT NULL,
	resource_id BIGINT NOT NULL,
	action VARCHAR(255) NOT NULL,
	CONSTRAINT word_share PRIMARY KEY (member_id, resource_id, action),
	CONSTRAINT word_share_member_fk FOREIGN KEY(member_id) REFERENCES schoolbook.members(id) ON UPDATE CASCADE ON DELETE CASCADE
);


CREATE OR REPLACE FUNCTION schoolbook.insert_users_members() RETURNS TRIGGER AS $$
    BEGIN
		IF (TG_OP = 'INSERT') THEN
            INSERT INTO schoolbook.members (id, user_id) VALUES (NEW.id, NEW.id);
            RETURN NEW;
        END IF;
        RETURN NULL;
    END;
$$ LANGUAGE plpgsql;

CREATE OR REPLACE FUNCTION schoolbook.insert_groups_members() RETURNS TRIGGER AS $$
    BEGIN
		IF (TG_OP = 'INSERT') THEN
            INSERT INTO schoolbook.members (id, group_id) VALUES (NEW.id, NEW.id);
            RETURN NEW;
        END IF;
        RETURN NULL;
    END;
$$ LANGUAGE plpgsql;

CREATE TRIGGER users_trigger
AFTER INSERT ON schoolbook.users
    FOR EACH ROW EXECUTE PROCEDURE schoolbook.insert_users_members();

CREATE TRIGGER groups_trigger
AFTER INSERT ON schoolbook.groups
    FOR EACH ROW EXECUTE PROCEDURE schoolbook.insert_groups_members();
    
INSERT INTO schoolbook.members (id, user_id) 
SELECT id as id1,id as id2 FROM schoolbook.users;

INSERT INTO schoolbook.members (id, group_id) 
SELECT id as id1,id as id2 FROM schoolbook.groups;

-- merge_users is only called for owner (not sharing receivers) so enable null user_name
alter table schoolbook.users alter column user_name drop not null;

CREATE TYPE schoolbook.share_tuple as (member_id VARCHAR(36), action VARCHAR(255));
