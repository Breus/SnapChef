package dev.blaauwendraad.recipe_book.service;

import dev.blaauwendraad.recipe_book.data.model.RoleName;
import dev.blaauwendraad.recipe_book.data.model.UserAccountEntity;
import dev.blaauwendraad.recipe_book.repository.RoleRepository;
import dev.blaauwendraad.recipe_book.repository.UserRepository;
import dev.blaauwendraad.recipe_book.service.model.UserSummary;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.transaction.Transactional;
import jakarta.ws.rs.BadRequestException;
import jakarta.ws.rs.ForbiddenException;
import jakarta.ws.rs.NotFoundException;
import java.util.List;

/**
 * Lets admins see all users and decide who is an admin. The role is read from the database, because an access token
 * still contains it for a few minutes after it was taken away.
 */
@ApplicationScoped
public class UserAdministrationService {
    private final UserRepository userRepository;
    private final RoleRepository roleRepository;

    public UserAdministrationService(UserRepository userRepository, RoleRepository roleRepository) {
        this.userRepository = userRepository;
        this.roleRepository = roleRepository;
    }

    @Transactional
    public List<UserSummary> listUsers(Long adminId) {
        requireAdmin(adminId);
        return userRepository.listSummaries();
    }

    /** Admins cannot take the role away from themselves, so that there is always an admin left. */
    @Transactional
    public void setAdmin(Long adminId, Long userId, boolean isAdmin) {
        requireAdmin(adminId);
        UserAccountEntity userAccount = userRepository.findById(userId);
        if (userAccount == null) {
            throw new NotFoundException("User with given userId does not exist");
        }
        if (isAdmin) {
            if (!userAccount.emailVerified) {
                throw new BadRequestException("The user has not confirmed their e-mail address");
            }
            userAccount.roles.add(roleRepository.findByName(RoleName.admin));
        } else {
            if (userId.equals(adminId)) {
                throw new BadRequestException("Admins cannot take the role away from themselves");
            }
            userAccount.roles.removeIf(role -> role.roleName == RoleName.admin);
        }
    }

    private void requireAdmin(Long userId) {
        UserAccountEntity userAccount = userRepository.findById(userId);
        if (userAccount == null || !userAccount.isAdmin()) {
            throw new ForbiddenException("Only admins can manage users");
        }
    }
}
