package com.abhikitchen.cart.service;

import com.abhikitchen.cart.domain.Cart;
import com.abhikitchen.cart.domain.CartItem;
import com.abhikitchen.cart.domain.CartItemAddon;
import com.abhikitchen.cart.repository.CartItemAddonRepository;
import com.abhikitchen.cart.repository.CartItemRepository;
import com.abhikitchen.cart.repository.CartRepository;
import com.abhikitchen.common.error.ApiException;
import com.abhikitchen.common.web.Money;
import com.abhikitchen.menu.service.MenuPricing;
import com.abhikitchen.menu.service.Selection;
import com.abhikitchen.users.service.AccountDeleted;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;
import org.springframework.context.event.EventListener;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class CartService {

    public static final int MAX_QUANTITY = 50;
    private static final int MAX_LINES = 50;

    private final CartRepository carts;
    private final CartItemRepository items;
    private final CartItemAddonRepository itemAddons;
    private final MenuPricing menu;

    CartService(CartRepository carts, CartItemRepository items, CartItemAddonRepository itemAddons, MenuPricing menu) {
        this.carts = carts;
        this.items = items;
        this.itemAddons = itemAddons;
        this.menu = menu;
    }

    @Transactional(readOnly = true)
    public CartView view(UUID customerId) {
        List<CartView.Line> lines = new ArrayList<>();
        BigDecimal subtotal = BigDecimal.ZERO;
        int count = 0;
        List<CartItem> stored = carts.findByCustomerId(customerId)
                .map(c -> items.findByCartIdOrderByCreatedAtAscIdAsc(c.getId()))
                .orElse(List.of());
        for (CartItem item : stored) {
            Selection s = menu.price(item.getFoodItemId(), addonsOf(item.getId()));
            BigDecimal total = s.unitPrice().multiply(BigDecimal.valueOf(item.getQuantity()));
            if (s.orderable()) {
                subtotal = subtotal.add(total);
                count += item.getQuantity();
            }
            lines.add(new CartView.Line(item.getId(), s.foodItemId(), s.name(), s.imageUrl(), item.getQuantity(),
                    s.extras().stream()
                            .map(e -> new CartView.Extra(e.id(), e.name(), Money.format(e.price()))).toList(),
                    Money.format(s.unitPrice()), Money.format(total), s.orderable(), s.problem()));
        }
        return new CartView(lines, count, Money.format(subtotal), lines.stream().anyMatch(l -> !l.orderable()));
    }

    @Transactional(readOnly = true)
    public List<CheckoutLine> contents(UUID customerId) {
        return carts.findByCustomerId(customerId)
                .map(c -> items.findByCartIdOrderByCreatedAtAscIdAsc(c.getId()))
                .orElse(List.of())
                .stream()
                .map(i -> new CheckoutLine(menu.price(i.getFoodItemId(), addonsOf(i.getId())), i.getQuantity()))
                .toList();
    }

    /** Holds the cart until the surrounding transaction ends, so one cart cannot become two orders. */
    public void hold(UUID customerId) {
        lock(customerId);
    }

    /** The same dish with the same add-ons is one line. */
    public CartView add(UUID customerId, UUID foodItemId, int quantity, Set<UUID> addonIds) {
        requireOrderable(foodItemId, addonIds);
        Cart cart = lock(customerId);
        List<CartItem> existing = items.findByCartId(cart.getId());
        CartItem same = existing.stream()
                .filter(i -> i.getFoodItemId().equals(foodItemId) && addonsOf(i.getId()).equals(addonIds))
                .findFirst()
                .orElse(null);
        if (same != null) {
            same.setQuantity(limited(same.getQuantity() + quantity));
        } else {
            if (existing.size() >= MAX_LINES) {
                throw new ApiException(HttpStatus.CONFLICT, "CART_FULL", "Your cart is full");
            }
            CartItem item = new CartItem();
            item.setCartId(cart.getId());
            item.setFoodItemId(foodItemId);
            item.setQuantity(limited(quantity));
            saveAddons(items.saveAndFlush(item).getId(), addonIds);
        }
        items.flush();
        return view(customerId);
    }

    public CartView change(UUID customerId, UUID lineId, int quantity, Set<UUID> addonIds) {
        Cart cart = lock(customerId);
        CartItem item = require(cart, lineId);
        requireOrderable(item.getFoodItemId(), addonIds);
        item.setQuantity(limited(quantity));
        if (!addonsOf(lineId).equals(addonIds)) {
            itemAddons.deleteFor(lineId);
            saveAddons(lineId, addonIds);
        }
        items.flush();
        return view(customerId);
    }

    public CartView remove(UUID customerId, UUID lineId) {
        Cart cart = lock(customerId);
        items.delete(require(cart, lineId));
        items.flush();
        return view(customerId);
    }

    public void clear(UUID customerId) {
        Cart cart = lock(customerId);
        items.deleteAll(items.findByCartId(cart.getId()));
    }

    @EventListener
    void onAccountDeleted(AccountDeleted event) {
        carts.findByCustomerId(event.userId()).ifPresent(cart -> {
            items.deleteAll(items.findByCartId(cart.getId()));
            items.flush();
            carts.delete(cart);
        });
    }

    private Cart lock(UUID customerId) {
        carts.createIfMissing(customerId);
        return carts.lockByCustomerId(customerId).orElseThrow();
    }

    private CartItem require(Cart cart, UUID lineId) {
        return items.findByIdAndCartId(lineId, cart.getId()).orElseThrow(
                () -> new ApiException(HttpStatus.NOT_FOUND, "CART_ITEM_NOT_FOUND", "That item is not in your cart"));
    }

    private void requireOrderable(UUID foodItemId, Set<UUID> addonIds) {
        Selection selection = menu.price(foodItemId, addonIds);
        if (!selection.orderable()) {
            throw new ApiException(HttpStatus.CONFLICT, selection.problemCode(), selection.problem());
        }
    }

    private Set<UUID> addonsOf(UUID lineId) {
        return itemAddons.findByCartItemId(lineId).stream().map(CartItemAddon::getAddonId).collect(Collectors.toSet());
    }

    private void saveAddons(UUID lineId, Set<UUID> addonIds) {
        itemAddons.saveAllAndFlush(addonIds.stream().map(addonId -> {
            CartItemAddon link = new CartItemAddon();
            link.setCartItemId(lineId);
            link.setAddonId(addonId);
            return link;
        }).toList());
    }

    private static int limited(int quantity) {
        if (quantity > MAX_QUANTITY) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "QUANTITY_TOO_LARGE",
                    "You can order up to " + MAX_QUANTITY + " of one item");
        }
        return quantity;
    }
}
