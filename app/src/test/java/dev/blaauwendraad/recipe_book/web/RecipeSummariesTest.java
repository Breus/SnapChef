package dev.blaauwendraad.recipe_book.web;

import static org.hamcrest.CoreMatchers.is;

import dev.blaauwendraad.recipe_book.data.model.RecipeEntity;
import dev.blaauwendraad.recipe_book.data.model.UserAccountEntity;
import dev.blaauwendraad.recipe_book.repository.RecipeRepository;
import dev.blaauwendraad.recipe_book.service.model.Ingredient;
import dev.blaauwendraad.recipe_book.service.model.PreparationStep;
import dev.blaauwendraad.recipe_book.service.model.PreparationTime;
import io.quarkus.narayana.jta.QuarkusTransaction;
import io.quarkus.test.junit.QuarkusTest;
import io.restassured.RestAssured;
import jakarta.inject.Inject;
import java.util.List;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

@QuarkusTest
class RecipeSummariesTest {
    private static final String TITLE = "Risotto";
    private static final String USERNAME = "summaries";

    @Inject
    RecipeRepository recipeRepository;

    @AfterEach
    void deleteRecipeAndAuthor() {
        QuarkusTransaction.requiringNew().run(() -> {
            RecipeEntity.<RecipeEntity>listAll().stream()
                    .filter(recipe -> recipe.title.equals(TITLE))
                    .forEach(RecipeEntity::delete);
            UserAccountEntity.delete("username", USERNAME);
        });
    }

    @Test
    void summariesContainIngredientsInOrder() {
        Long recipeId = createRecipe();

        RestAssured.given()
                .when()
                .get("/api/recipes/summaries/ALL")
                .then()
                .statusCode(200)
                .body(
                        "recipeSummaries.find { it.id == " + recipeId + " }.ingredients",
                        is(List.of("200g rice", "1 onion")));
    }

    @Test
    void recipesContainIngredientsAndStepsInOrder() {
        Long recipeId = createRecipe();

        String recipe = "recipes.find { it.id == " + recipeId + " }";
        RestAssured.given()
                .when()
                .get("/api/recipes")
                .then()
                .statusCode(200)
                .body(recipe + ".ingredients.description", is(List.of("200g rice", "1 onion")))
                .body(recipe + ".preparationSteps.description", is(List.of("Stir", "Serve")))
                .body(recipe + ".author.username", is(USERNAME));
    }

    private Long createRecipe() {
        return QuarkusTransaction.requiringNew().call(() -> {
            UserAccountEntity author = new UserAccountEntity();
            author.username = USERNAME;
            author.passwordHash = "hash";
            author.emailAddress = "summaries@example.com";
            author.persist();
            return recipeRepository.persistRecipeEntity(
                    null,
                    author,
                    TITLE,
                    null,
                    4,
                    PreparationTime.MIN_30_45,
                    List.of(new Ingredient("200g rice"), new Ingredient("1 onion")),
                    List.of(new PreparationStep("Stir"), new PreparationStep("Serve")));
        });
    }
}
