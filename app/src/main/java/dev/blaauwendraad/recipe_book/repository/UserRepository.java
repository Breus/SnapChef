package dev.blaauwendraad.recipe_book.repository;

import dev.blaauwendraad.recipe_book.data.model.RecipeEntity;
import dev.blaauwendraad.recipe_book.data.model.RoleName;
import dev.blaauwendraad.recipe_book.data.model.UserAccountEntity;
import dev.blaauwendraad.recipe_book.service.model.UserRole;
import dev.blaauwendraad.recipe_book.service.model.UserSummary;
import io.quarkus.hibernate.orm.panache.PanacheRepository;
import jakarta.annotation.Nullable;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.transaction.Transactional;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

@ApplicationScoped
public class UserRepository implements PanacheRepository<UserAccountEntity> {
    private final RoleRepository roleRepository;

    @Inject
    public UserRepository(RoleRepository roleRepository) {
        this.roleRepository = roleRepository;
    }

    public List<Long> listFavoriteRecipeIds(Long userId) {
        UserAccountEntity userAccountEntity = UserAccountEntity.findById(userId);
        if (userAccountEntity == null) {
            throw new IllegalArgumentException("No user found for the provided userId");
        }
        return userAccountEntity.favoriteRecipes.stream()
                .map(recipe -> recipe.id)
                .toList();
    }

    @Transactional
    public UserAccountEntity addFavoriteRecipe(Long userId, Long recipeId) {
        UserAccountEntity userAccountEntity = UserAccountEntity.findById(userId);
        if (userAccountEntity == null) {
            throw new IllegalArgumentException("User not found");
        }
        RecipeEntity recipeEntity = RecipeEntity.findById(recipeId);
        if (recipeEntity == null) {
            throw new IllegalArgumentException("Recipe not found");
        }
        if (userAccountEntity.favoriteRecipes.contains(recipeEntity)) {
            // do nothing, already a favorite recipe
            return userAccountEntity;
        }
        userAccountEntity.favoriteRecipes.add(recipeEntity);
        userAccountEntity.persist();
        return userAccountEntity;
    }

    @Transactional
    public UserAccountEntity removeFavoriteRecipe(Long userId, Long recipeId) {
        UserAccountEntity userAccountEntity = UserAccountEntity.findById(userId);
        if (userAccountEntity == null) {
            throw new IllegalArgumentException("User not found");
        }
        RecipeEntity recipeEntity = RecipeEntity.findById(recipeId);
        if (recipeEntity == null) {
            throw new IllegalArgumentException("Recipe not found");
        }
        if (!userAccountEntity.favoriteRecipes.contains(recipeEntity)) {
            // do nothing, not a favorite recipe
            return userAccountEntity;
        }
        userAccountEntity.favoriteRecipes.remove(recipeEntity);
        userAccountEntity.persist();
        return userAccountEntity;
    }

    @Transactional
    public UserAccountEntity createUser(
            String username, String passwordHash, String emailAddress, Set<UserRole> roles) {
        UserAccountEntity user = new UserAccountEntity();
        user.username = username;
        user.passwordHash = passwordHash;
        user.emailAddress = emailAddress;
        user.roles = roles.stream().map(roleRepository::getRoleEntity).collect(Collectors.toSet());
        user.persist();
        return user;
    }

    @Transactional
    public void deleteAndFlush(UserAccountEntity userAccountEntity) {
        delete(userAccountEntity);
        flush();
    }

    @Nullable
    public UserAccountEntity findByUsername(String username) {
        return UserAccountEntity.find("username", username).firstResult();
    }

    /** Returns the user with exactly this username, or else the only user whose username differs in case. */
    @Nullable
    public UserAccountEntity findByUsernameIgnoringCase(String username) {
        List<UserAccountEntity> users = list("lower(username) = lower(?1)", username);
        return users.stream()
                .filter(user -> users.size() == 1 || user.username.equals(username))
                .findFirst()
                .orElse(null);
    }

    /** Returns the usernames that start with the text, for users with a confirmed e-mail address. */
    public List<String> findUsernamesStartingWith(String text, List<Long> excludedUserIds, int maxResults) {
        return find(
                        "emailVerified and locate(lower(?1), lower(username)) = 1 and id not in ?2 order by length(username), username",
                        text,
                        excludedUserIds)
                .page(0, maxResults)
                .stream()
                .map(user -> user.username)
                .toList();
    }

    /** Returns all users, sorted by username. */
    public List<UserSummary> listSummaries() {
        return getEntityManager()
                .createQuery("""
                        select user.id, user.username, user.emailAddress, user.emailVerified,
                            case when exists (select 1 from user.roles role where role.roleName = :admin)
                                then true else false end
                        from UserAccountEntity user
                        order by lower(user.username)
                        """, UserSummary.class)
                .setParameter("admin", RoleName.admin)
                .getResultList();
    }

    /** Ignores the difference between uppercase and lowercase letters, but prefers an exact match. */
    @Nullable
    public UserAccountEntity findByEmail(String emailAddress) {
        return UserAccountEntity.find(
                        "lower(emailAddress) = lower(?1) order by case when emailAddress = ?1 then 0 else 1 end",
                        emailAddress)
                .firstResult();
    }
}
