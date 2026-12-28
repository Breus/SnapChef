package dev.blaauwendraad.recipe_book.service;

import dev.blaauwendraad.recipe_book.data.model.RecipeEntity;
import dev.blaauwendraad.recipe_book.data.model.UserAccountEntity;
import dev.blaauwendraad.recipe_book.repository.RecipeRepository;
import dev.blaauwendraad.recipe_book.repository.UserRepository;
import dev.blaauwendraad.recipe_book.service.model.Author;
import dev.blaauwendraad.recipe_book.service.model.Ingredient;
import dev.blaauwendraad.recipe_book.service.model.PreparationStep;
import dev.blaauwendraad.recipe_book.service.model.PreparationTime;
import dev.blaauwendraad.recipe_book.service.model.Recipe;
import dev.blaauwendraad.recipe_book.service.model.RecipeSummary;
import dev.blaauwendraad.recipe_book.web.model.RecipeSummariesFilter;
import jakarta.annotation.Nullable;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.transaction.Transactional;
import java.util.List;
import java.util.stream.Collectors;

@ApplicationScoped
public class RecipeService {
    private final UserRepository userRepository;
    private final RecipeRepository recipeRepository;

    @Inject
    public RecipeService(UserRepository userRepository, RecipeRepository recipeRepository) {
        this.userRepository = userRepository;
        this.recipeRepository = recipeRepository;
    }

    public List<RecipeSummary> getAllRecipeSummaries(
            RecipeSummariesFilter recipeSummariesFilter, @Nullable Long userId) {
        switch (recipeSummariesFilter) {
            case ALL -> {
                return recipeRepository.listAll().stream()
                        .map(this::toRecipeSummary)
                        .toList();
            }
            case MY -> {
                if (userId == null) {
                    throw new IllegalArgumentException("UserId must be provided when using the MY filter");
                }
                return recipeRepository.listRecipesAuthoredBy(userId).stream()
                        .map(this::toRecipeSummary)
                        .toList();
            }
            case FAVORITES -> {
                if (userId == null) {
                    throw new IllegalArgumentException("UserId must be provided when using the FAVORITES filter");
                }
                return recipeRepository.listRecipesByIds(userRepository.listFavoriteRecipeIds(userId)).stream()
                        .map(this::toRecipeSummary)
                        .toList();
            }
            case null, default -> throw new IllegalArgumentException("Invalid recipe summaries filter provided");
        }
    }

    private RecipeSummary toRecipeSummary(RecipeEntity recipeEntity) {
        return new RecipeSummary(
                recipeEntity.id,
                recipeEntity.title,
                recipeEntity.description,
                recipeEntity.numServings,
                recipeEntity.preparationTime,
                recipeEntity.author == null ? null : new Author(recipeEntity.author.id, recipeEntity.author.username),
                recipeEntity.ingredients.stream()
                        .map(ingredient -> ingredient.description)
                        .toList());
    }

    public List<Recipe> getAllRecipes() {
        return recipeRepository.listAll().stream().map(RecipeService::toRecipe).toList();
    }

    @Nullable
    public Recipe getRecipeById(Long recipeId) {
        RecipeEntity recipeEntity = recipeRepository.findById(recipeId);
        if (recipeEntity == null) {
            return null;
        }
        return toRecipe(recipeEntity);
    }

    private static Recipe toRecipe(RecipeEntity recipeEntity) {
        return new Recipe(
                recipeEntity.id,
                recipeEntity.title,
                recipeEntity.description,
                recipeEntity.numServings,
                recipeEntity.preparationTime,
                recipeEntity.author == null ? null : new Author(recipeEntity.author.id, recipeEntity.author.username),
                recipeEntity.ingredients.stream()
                        .map(ingredient -> new Ingredient(ingredient.description))
                        .collect(Collectors.toList()),
                recipeEntity.preparationSteps.stream()
                        .map(step -> new PreparationStep(step.description))
                        .collect(Collectors.toList()));
    }

    @Transactional
    public Long createRecipe(
            String title,
            @Nullable String description,
            Integer numServings,
            PreparationTime preparationTime,
            Long userId,
            List<Ingredient> ingredients,
            List<PreparationStep> preparationSteps) {
        UserAccountEntity userAccountEntity = userRepository.findById(userId);
        if (userAccountEntity == null) {
            throw new IllegalArgumentException("Author with userId " + userId + " does not exist");
        }
        return recipeRepository.persistRecipeEntity(
                null,
                userAccountEntity,
                title,
                description,
                numServings,
                preparationTime,
                ingredients,
                preparationSteps);
    }

    @Transactional
    public void deleteRecipe(Long recipeId, Long userId) {
        UserAccountEntity userAccount = userRepository.findById(userId);
        if (userAccount == null) {
            throw new IllegalArgumentException("User with userId " + userId + " does not exist");
        }
        RecipeEntity recipeEntity = RecipeEntity.findById(recipeId);
        if (recipeEntity == null) {
            throw new IllegalArgumentException("Recipe with recipeId " + recipeId + " does not exist");
        }
        requireMayChange(userAccount, recipeEntity);
        userAccount.favoriteRecipes.remove(recipeEntity);
        recipeRepository.deleteById(recipeId);
    }

    @Transactional
    public void updateRecipe(
            Long recipeId,
            String title,
            @Nullable String description,
            Integer numServings,
            PreparationTime preparationTime,
            Long userId,
            List<Ingredient> ingredients,
            List<PreparationStep> preparationSteps) {
        UserAccountEntity userAccount = userRepository.findById(userId);
        if (userAccount == null) {
            throw new IllegalArgumentException("User with userId " + userId + " does not exist");
        }
        RecipeEntity existingRecipeEntity = RecipeEntity.findById(recipeId);
        if (existingRecipeEntity == null) {
            throw new IllegalArgumentException("Recipe with recipeId " + recipeId + " does not exist");
        }
        requireMayChange(userAccount, existingRecipeEntity);
        recipeRepository.persistRecipeEntity(
                existingRecipeEntity,
                existingRecipeEntity.author,
                title,
                description,
                numServings,
                preparationTime,
                ingredients,
                preparationSteps);
    }

    private static void requireMayChange(UserAccountEntity userAccount, RecipeEntity recipe) {
        boolean isAuthor = recipe.author != null && recipe.author.id.equals(userAccount.id);
        if (!isAuthor && !userAccount.isAdmin()) {
            throw new IllegalArgumentException("User with userId " + userAccount.id
                    + " is not an admin or the author of the recipe with recipeId " + recipe.id);
        }
    }
}
