package dev.blaauwendraad.recipe_book.web;

import dev.blaauwendraad.recipe_book.service.ShoppingListService;
import dev.blaauwendraad.recipe_book.service.exception.ShoppingListException;
import dev.blaauwendraad.recipe_book.service.model.ShoppingList;
import dev.blaauwendraad.recipe_book.web.model.AddShoppingListItemsRequest;
import dev.blaauwendraad.recipe_book.web.model.InviteToShoppingListRequest;
import dev.blaauwendraad.recipe_book.web.model.InviteeSuggestionsResponse;
import dev.blaauwendraad.recipe_book.web.model.ShoppingListDto;
import dev.blaauwendraad.recipe_book.web.model.ShoppingListInvitationDto;
import dev.blaauwendraad.recipe_book.web.model.ShoppingListItemDto;
import dev.blaauwendraad.recipe_book.web.model.ShoppingListMemberDto;
import dev.blaauwendraad.recipe_book.web.model.ShoppingListOwnerDto;
import dev.blaauwendraad.recipe_book.web.model.ShoppingListResponse;
import dev.blaauwendraad.recipe_book.web.model.UpdateShoppingListItemRequest;
import jakarta.annotation.security.RolesAllowed;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import jakarta.ws.rs.Consumes;
import jakarta.ws.rs.DELETE;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.PATCH;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.PathParam;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.QueryParam;
import jakarta.ws.rs.core.MediaType;
import org.eclipse.microprofile.jwt.JsonWebToken;

/** The shopping list that the logged-in user currently uses. Every change returns the list as it is afterwards. */
@ApplicationScoped
@Path("/api/shopping-list")
@RolesAllowed({"admin", "user"})
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
public class ShoppingListResource {
    private final ShoppingListService shoppingListService;

    @Inject
    JsonWebToken jwt;

    @Inject
    public ShoppingListResource(ShoppingListService shoppingListService) {
        this.shoppingListService = shoppingListService;
    }

    @GET
    public ShoppingListResponse getShoppingList() {
        return toResponse(shoppingListService.getShoppingList(currentUserId()));
    }

    @POST
    @Path("/items")
    public ShoppingListResponse addItems(@Valid @NotNull AddShoppingListItemsRequest request)
            throws ShoppingListException {
        return toResponse(shoppingListService.addItems(
                currentUserId(), request.descriptions(), Boolean.TRUE.equals(request.checked())));
    }

    @PATCH
    @Path("/items/{itemId}")
    public ShoppingListResponse updateItem(
            @PathParam("itemId") Long itemId, @Valid @NotNull UpdateShoppingListItemRequest request)
            throws ShoppingListException {
        return toResponse(
                shoppingListService.updateItem(currentUserId(), itemId, request.description(), request.checked()));
    }

    /** Empties the list. Items that were added after the last one that the user has seen stay on it. */
    @DELETE
    @Path("/items")
    public ShoppingListResponse deleteItems(@QueryParam("lastSeenItemId") @NotNull Long lastSeenItemId) {
        return toResponse(shoppingListService.deleteItemsUpTo(currentUserId(), lastSeenItemId));
    }

    @DELETE
    @Path("/items/{itemId}")
    public ShoppingListResponse deleteItem(@PathParam("itemId") Long itemId) {
        return toResponse(shoppingListService.deleteItem(currentUserId(), itemId));
    }

    @DELETE
    @Path("/checked-items")
    public ShoppingListResponse deleteCheckedItems() {
        return toResponse(shoppingListService.deleteCheckedItems(currentUserId()));
    }

    @GET
    @Path("/invitee-suggestions")
    public InviteeSuggestionsResponse suggestInvitees(@QueryParam("text") @NotNull @Size(max = 50) String text) {
        return new InviteeSuggestionsResponse(shoppingListService.suggestInvitees(currentUserId(), text));
    }

    @POST
    @Path("/members")
    public ShoppingListResponse invite(@Valid @NotNull InviteToShoppingListRequest request)
            throws ShoppingListException {
        return toResponse(shoppingListService.invite(currentUserId(), request.username()));
    }

    @DELETE
    @Path("/members/{memberId}")
    public ShoppingListResponse removeMember(@PathParam("memberId") Long memberId) {
        return toResponse(shoppingListService.removeMember(currentUserId(), memberId));
    }

    @POST
    @Path("/invitations/{invitationId}/accept")
    public ShoppingListResponse acceptInvitation(@PathParam("invitationId") Long invitationId)
            throws ShoppingListException {
        return toResponse(shoppingListService.acceptInvitation(currentUserId(), invitationId));
    }

    @DELETE
    @Path("/invitations/{invitationId}")
    public ShoppingListResponse declineInvitation(@PathParam("invitationId") Long invitationId) {
        return toResponse(shoppingListService.declineInvitation(currentUserId(), invitationId));
    }

    @POST
    @Path("/leave")
    public ShoppingListResponse leaveSharedList() {
        return toResponse(shoppingListService.leaveSharedList(currentUserId()));
    }

    private Long currentUserId() {
        return Long.valueOf(jwt.getName());
    }

    private static ShoppingListResponse toResponse(ShoppingList shoppingList) {
        return new ShoppingListResponse(new ShoppingListDto(
                new ShoppingListOwnerDto(
                        shoppingList.owner().userId(), shoppingList.owner().username()),
                shoppingList.members().stream()
                        .map(member -> new ShoppingListMemberDto(member.userId(), member.username(), member.accepted()))
                        .toList(),
                shoppingList.items().stream()
                        .map(item -> new ShoppingListItemDto(item.id(), item.description(), item.checked()))
                        .toList(),
                shoppingList.invitations().stream()
                        .map(invitation -> new ShoppingListInvitationDto(invitation.id(), invitation.ownerName()))
                        .toList()));
    }
}
