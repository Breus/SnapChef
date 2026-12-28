CREATE TABLE shopping_list
(
    id       BIGSERIAL PRIMARY KEY,
    name     VARCHAR(100) NOT NULL,
    owner_id BIGINT       NOT NULL REFERENCES user_account (id) ON DELETE CASCADE
);
CREATE INDEX shopping_list_owner_id_idx ON shopping_list (owner_id);

-- The users an owner shares a shopping list with
CREATE TABLE shopping_list_member
(
    shopping_list_id BIGINT NOT NULL REFERENCES shopping_list (id) ON DELETE CASCADE,
    user_account_id  BIGINT NOT NULL REFERENCES user_account (id) ON DELETE CASCADE,
    PRIMARY KEY (shopping_list_id, user_account_id)
);
CREATE INDEX shopping_list_member_user_account_id_idx ON shopping_list_member (user_account_id);

CREATE TABLE shopping_list_item
(
    id               BIGSERIAL PRIMARY KEY,
    shopping_list_id BIGINT       NOT NULL REFERENCES shopping_list (id) ON DELETE CASCADE,
    description      VARCHAR(200) NOT NULL,
    checked          BOOLEAN      NOT NULL DEFAULT FALSE
);
CREATE INDEX shopping_list_item_shopping_list_id_idx ON shopping_list_item (shopping_list_id);
