package dev.blaauwendraad.recipe_book.web;

import dev.blaauwendraad.recipe_book.service.ShoppingListService;
import dev.blaauwendraad.recipe_book.service.exception.ShoppingListException;
import dev.blaauwendraad.recipe_book.service.model.ShoppingList;
import dev.blaauwendraad.recipe_book.service.model.ShoppingListUser;
import dev.blaauwendraad.recipe_book.web.model.AddShoppingListItemsRequest;
import dev.blaauwendraad.recipe_book.web.model.AddShoppingListMemberRequest;
import dev.blaauwendraad.recipe_book.web.model.SaveShoppingListRequest;
import dev.blaauwendraad.recipe_book.web.model.ShoppingListDto;
import dev.blaauwendraad.recipe_book.web.model.ShoppingListItemDto;
import dev.blaauwendraad.recipe_book.web.model.ShoppingListResponse;
import dev.blaauwendraad.recipe_book.web.model.ShoppingListUserDto;
import dev.blaauwendraad.recipe_book.web.model.ShoppingListsResponse;
import dev.blaauwendraad.recipe_book.web.model.UpdateShoppingListItemRequest;
import jakarta.annotation.security.RolesAllowed;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.ws.rs.Consumes;
import jakarta.ws.rs.DELETE;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.PATCH;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.PUT;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.PathParam;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.MediaType;
import org.eclipse.microprofile.jwt.JsonWebToken;

@ApplicationScoped
@Path("/api/shopping-lists")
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
    public ShoppingListsResponse getShoppingLists() {
        return new ShoppingListsResponse(shoppingListService.getShoppingLists(currentUserId()).stream()
                .map(ShoppingListResource::toDto)
                .toList());
    }

    @POST
    public ShoppingListResponse createShoppingList(@Valid @NotNull SaveShoppingListRequest request)
            throws ShoppingListException {
        return toResponse(shoppingListService.createShoppingList(currentUserId(), request.name()));
    }

    @PUT
    @Path("/{shoppingListId}")
    public ShoppingListResponse renameShoppingList(
            @PathParam("shoppingListId") Long shoppingListId, @Valid @NotNull SaveShoppingListRequest request) {
        return toResponse(shoppingListService.renameShoppingList(currentUserId(), shoppingListId, request.name()));
    }

    @DELETE
    @Path("/{shoppingListId}")
    public void deleteShoppingList(@PathParam("shoppingListId") Long shoppingListId) {
        shoppingListService.deleteShoppingList(currentUserId(), shoppingListId);
    }

    @POST
    @Path("/{shoppingListId}/members")
    public ShoppingListResponse addMember(
            @PathParam("shoppingListId") Long shoppingListId, @Valid @NotNull AddShoppingListMemberRequest request)
            throws ShoppingListException {
        return toResponse(shoppingListService.addMember(currentUserId(), shoppingListId, request.username()));
    }

    @DELETE
    @Path("/{shoppingListId}/members/{memberId}")
    public void removeMember(@PathParam("shoppingListId") Long shoppingListId, @PathParam("memberId") Long memberId) {
        shoppingListService.removeMember(currentUserId(), shoppingListId, memberId);
    }

    @POST
    @Path("/{shoppingListId}/items")
    public ShoppingListResponse addItems(
            @PathParam("shoppingListId") Long shoppingListId, @Valid @NotNull AddShoppingListItemsRequest request)
            throws ShoppingListException {
        return toResponse(shoppingListService.addItems(currentUserId(), shoppingListId, request.descriptions()));
    }

    @PATCH
    @Path("/{shoppingListId}/items/{itemId}")
    public ShoppingListResponse updateItem(
            @PathParam("shoppingListId") Long shoppingListId,
            @PathParam("itemId") Long itemId,
            @Valid @NotNull UpdateShoppingListItemRequest request)
            throws ShoppingListException {
        return toResponse(shoppingListService.updateItem(
                currentUserId(), shoppingListId, itemId, request.description(), request.checked()));
    }

    @DELETE
    @Path("/{shoppingListId}/items/{itemId}")
    public ShoppingListResponse deleteItem(
            @PathParam("shoppingListId") Long shoppingListId, @PathParam("itemId") Long itemId) {
        return toResponse(shoppingListService.deleteItem(currentUserId(), shoppingListId, itemId));
    }

    @DELETE
    @Path("/{shoppingListId}/checked-items")
    public ShoppingListResponse deleteCheckedItems(@PathParam("shoppingListId") Long shoppingListId) {
        return toResponse(shoppingListService.deleteCheckedItems(currentUserId(), shoppingListId));
    }

    private Long currentUserId() {
        return Long.valueOf(jwt.getName());
    }

    private static ShoppingListResponse toResponse(ShoppingList shoppingList) {
        return new ShoppingListResponse(toDto(shoppingList));
    }

    private static ShoppingListDto toDto(ShoppingList shoppingList) {
        return new ShoppingListDto(
                shoppingList.id(),
                shoppingList.name(),
                toDto(shoppingList.owner()),
                shoppingList.members().stream().map(ShoppingListResource::toDto).toList(),
                shoppingList.items().stream()
                        .map(item -> new ShoppingListItemDto(item.id(), item.description(), item.checked()))
                        .toList());
    }

    private static ShoppingListUserDto toDto(ShoppingListUser user) {
        return new ShoppingListUserDto(user.id(), user.username());
    }
}
