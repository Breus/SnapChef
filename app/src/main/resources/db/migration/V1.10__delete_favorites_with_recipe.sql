ALTER TABLE user_favorite_recipe
    DROP CONSTRAINT user_favorite_recipe_recipe_id_fkey,
    ADD CONSTRAINT user_favorite_recipe_recipe_id_fkey
        FOREIGN KEY (recipe_id) REFERENCES recipe (id) ON DELETE CASCADE;
