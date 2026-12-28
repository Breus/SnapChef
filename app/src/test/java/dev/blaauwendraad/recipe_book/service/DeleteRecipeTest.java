package dev.blaauwendraad.recipe_book.service;

import dev.blaauwendraad.recipe_book.data.model.RecipeEntity;
import dev.blaauwendraad.recipe_book.data.model.UserAccountEntity;
import dev.blaauwendraad.recipe_book.repository.UserRepository;
import dev.blaauwendraad.recipe_book.service.model.Ingredient;
import dev.blaauwendraad.recipe_book.service.model.PreparationStep;
import dev.blaauwendraad.recipe_book.service.model.PreparationTime;
import io.quarkus.narayana.jta.QuarkusTransaction;
import io.quarkus.test.junit.QuarkusTest;
import jakarta.inject.Inject;
import java.util.List;
import org.assertj.core.api.Assertions;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

@QuarkusTest
class DeleteRecipeTest {
    @Inject
    RecipeService recipeService;

    @Inject
    UserRepository userRepository;

    private Long authorId;
    private Long otherUserId;
    private Long recipeId;

    @BeforeEach
    void createRecipe() {
        authorId = createUser("author");
        otherUserId = createUser("reader");
        recipeId = createRecipe("Soup");
    }

    @AfterEach
    void deleteUsers() {
        QuarkusTransaction.requiringNew().run(() -> {
            RecipeEntity.<RecipeEntity>list("author.id", authorId).forEach(RecipeEntity::delete);
            UserAccountEntity.deleteById(authorId);
            UserAccountEntity.deleteById(otherUserId);
        });
    }

    @Test
    void recipeSavedByUsersIsDeletedFromTheirFavorites() {
        Long otherRecipeId = createRecipe("Salad");
        userRepository.addFavoriteRecipe(authorId, recipeId);
        userRepository.addFavoriteRecipe(otherUserId, recipeId);
        userRepository.addFavoriteRecipe(otherUserId, otherRecipeId);

        recipeService.deleteRecipe(recipeId, authorId);

        Assertions.assertThat(favoritesOf(authorId)).isEmpty();
        Assertions.assertThat(favoritesOf(otherUserId)).containsExactly(otherRecipeId);
        QuarkusTransaction.requiringNew()
                .run(() -> Assertions.assertThat(RecipeEntity.<RecipeEntity>findByIdOptional(recipeId))
                        .isEmpty());
    }

    @Test
    void savedRecipeOfSomeoneElseCannotBeDeleted() {
        userRepository.addFavoriteRecipe(otherUserId, recipeId);

        Assertions.assertThatThrownBy(() -> recipeService.deleteRecipe(recipeId, otherUserId))
                .isInstanceOf(IllegalArgumentException.class);

        Assertions.assertThat(favoritesOf(otherUserId)).containsExactly(recipeId);
    }

    private List<Long> favoritesOf(Long userId) {
        return QuarkusTransaction.requiringNew().call(() -> userRepository.listFavoriteRecipeIds(userId));
    }

    private Long createRecipe(String title) {
        return recipeService.createRecipe(
                title,
                null,
                2,
                PreparationTime.MIN_0_15,
                authorId,
                List.of(new Ingredient("Water")),
                List.of(new PreparationStep("Boil")));
    }

    private static Long createUser(String username) {
        return QuarkusTransaction.requiringNew().call(() -> {
            UserAccountEntity userAccount = new UserAccountEntity();
            userAccount.username = username;
            userAccount.passwordHash = "hash";
            userAccount.emailAddress = username + "@example.com";
            userAccount.persist();
            return userAccount.id;
        });
    }
}
