-- Moves everything to the oldest list of each owner
UPDATE shopping_list_item item
SET shopping_list_id = (SELECT MIN(own.id) FROM shopping_list own WHERE own.owner_id = list.owner_id)
FROM shopping_list list
WHERE list.id = item.shopping_list_id;
DELETE
FROM shopping_list list
WHERE EXISTS (SELECT 1 FROM shopping_list older WHERE older.owner_id = list.owner_id AND older.id < list.id);

ALTER TABLE shopping_list
    DROP COLUMN name;
DROP INDEX shopping_list_owner_id_idx;
ALTER TABLE shopping_list
    ADD CONSTRAINT shopping_list_owner_id_key UNIQUE (owner_id);

-- Someone who is invited uses the list of the owner instead of their own once they accept
DROP TABLE shopping_list_member;
CREATE TABLE shopping_list_member
(
    id               BIGSERIAL PRIMARY KEY,
    shopping_list_id BIGINT  NOT NULL REFERENCES shopping_list (id) ON DELETE CASCADE,
    user_account_id  BIGINT  NOT NULL REFERENCES user_account (id) ON DELETE CASCADE,
    accepted         BOOLEAN NOT NULL DEFAULT FALSE,
    UNIQUE (shopping_list_id, user_account_id)
);
CREATE INDEX shopping_list_member_user_account_id_idx ON shopping_list_member (user_account_id);
CREATE UNIQUE INDEX shopping_list_member_accepted_idx ON shopping_list_member (user_account_id) WHERE accepted;
