package dev.blaauwendraad.recipe_book.service;

import dev.blaauwendraad.recipe_book.data.model.RecipeEntity;
import dev.blaauwendraad.recipe_book.data.model.UserAccountEntity;
import dev.blaauwendraad.recipe_book.repository.UserRepository;
import dev.blaauwendraad.recipe_book.service.model.Author;
import dev.blaauwendraad.recipe_book.service.model.Ingredient;
import dev.blaauwendraad.recipe_book.service.model.PreparationStep;
import dev.blaauwendraad.recipe_book.service.model.PreparationTime;
import dev.blaauwendraad.recipe_book.service.model.UserRole;
import io.quarkus.narayana.jta.QuarkusTransaction;
import io.quarkus.test.junit.QuarkusTest;
import jakarta.inject.Inject;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import org.assertj.core.api.Assertions;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

@QuarkusTest
class AdminRecipeTest {
    @Inject
    RecipeService recipeService;

    @Inject
    UserRepository userRepository;

    private Long authorId;
    private Long readerId;
    private Long adminId;
    private Long recipeId;

    @BeforeEach
    void createRecipe() {
        authorId = createUser("author", UserRole.user);
        readerId = createUser("reader", UserRole.user);
        adminId = createUser("admin", UserRole.user, UserRole.admin);
        recipeId = recipeService.createRecipe(
                "Soup",
                null,
                2,
                PreparationTime.MIN_0_15,
                authorId,
                List.of(new Ingredient("Water")),
                List.of(new PreparationStep("Boil")));
    }

    @AfterEach
    void deleteUsers() {
        QuarkusTransaction.requiringNew().run(() -> {
            RecipeEntity.<RecipeEntity>list("author.id", authorId).forEach(RecipeEntity::delete);
            UserAccountEntity.delete("id in ?1", List.of(authorId, readerId, adminId));
        });
    }

    @Test
    void adminEditsRecipeOfSomeoneElseAndAuthorStays() {
        updateTitle("Tomato soup", adminId);

        var recipe = Objects.requireNonNull(recipeService.getRecipeById(recipeId));
        Assertions.assertThat(recipe.title()).isEqualTo("Tomato soup");
        Assertions.assertThat(recipe.author()).isEqualTo(new Author(authorId, "author"));
    }

    @Test
    void adminDeletesRecipeOfSomeoneElse() {
        recipeService.deleteRecipe(recipeId, adminId);

        Assertions.assertThat(countRecipes()).isZero();
    }

    @Test
    void otherUsersCannotEditOrDelete() {
        Assertions.assertThatThrownBy(() -> updateTitle("Hacked", readerId))
                .isInstanceOf(IllegalArgumentException.class);
        Assertions.assertThatThrownBy(() -> recipeService.deleteRecipe(recipeId, readerId))
                .isInstanceOf(IllegalArgumentException.class);

        Assertions.assertThat(countRecipes()).isEqualTo(1);
    }

    private void updateTitle(String title, Long userId) {
        recipeService.updateRecipe(
                recipeId,
                title,
                null,
                2,
                PreparationTime.MIN_0_15,
                userId,
                List.of(new Ingredient("Water")),
                List.of(new PreparationStep("Boil")));
    }

    private long countRecipes() {
        return QuarkusTransaction.requiringNew().call(() -> RecipeEntity.count("id", recipeId));
    }

    private Long createUser(String username, UserRole... roles) {
        return QuarkusTransaction.requiringNew()
                .call(() -> userRepository.createUser(username, "hash", username + "@example.com", Set.of(roles)).id);
    }
}
