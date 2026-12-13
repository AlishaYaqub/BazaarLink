package com.ecommerce.project.service;

import com.ecommerce.project.exceptions.ResourceNotFoundException;
import com.ecommerce.project.exceptions.V1ApiException;
import com.ecommerce.project.model.*;
import com.ecommerce.project.payload.CartDTO;
import com.ecommerce.project.payload.CartItemDTO;
import com.ecommerce.project.payload.ProductDTO;
import com.ecommerce.project.repositories.CartItemRepository;
import com.ecommerce.project.repositories.CartRepository;
import com.ecommerce.project.repositories.OfferRepository;
import com.ecommerce.project.repositories.ProductRepository;
import com.ecommerce.project.util.AuthUtil;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.List;

@Service
public class CartServiceImpl implements CartService {

    @Autowired
    private CartRepository cartRepository;

    @Autowired
    private AuthUtil authUtil;

    @Autowired
    private ProductRepository productRepository;

    @Autowired
    private CartItemRepository cartItemRepository;

    @Autowired
    private OfferRepository offerRepository;

    @Value("${image.base.url}")
    private String imageBaseUrl;

    private String constructImageUrl(String imageName) {
        if (imageName == null || imageName.isBlank() || "default.png".equals(imageName)) {
            return imageBaseUrl.endsWith("/") ? imageBaseUrl + "default.svg" : imageBaseUrl + "/default.svg";
        }
        if (imageName.startsWith("http://") || imageName.startsWith("https://")) {
            return imageName;
        }
        return imageBaseUrl.endsWith("/") ? imageBaseUrl + imageName : imageBaseUrl + "/" + imageName;
    }

    private BigDecimal recalculateTotal(Cart cart) {
        BigDecimal total = BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
        for (CartItem item : cart.getCartItems()) {
            BigDecimal line = item.getProductPrice()
                    .multiply(BigDecimal.valueOf(item.getQuantity()))
                    .setScale(2, RoundingMode.HALF_UP);
            total = total.add(line);
        }
        cart.setTotalPrice(total);
        return total;
    }

    private CartDTO toCartDto(Cart cart) {
        CartDTO dto = new CartDTO();
        dto.setCartId(cart.getCartId());
        dto.setTotalPrice(cart.getTotalPrice() != null
                ? cart.getTotalPrice().setScale(2, RoundingMode.HALF_UP)
                : BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP));
        dto.setCurrency("PKR");

        List<ProductDTO> products = new ArrayList<>();
        for (CartItem item : cart.getCartItems()) {
            Product p = item.getProduct();
            ProductDTO pd = new ProductDTO();
            pd.setProductId(p.getProductId());
            pd.setPublicId(p.getPublicId());
            pd.setProductName(p.getProductName());
            pd.setImage(constructImageUrl(p.getImage()));
            pd.setDescription(p.getDescription());
            pd.setQuantity(item.getQuantity());
            pd.setAvailableStock(p.getQuantity());
            pd.setPrice(p.getPrice());
            pd.setDiscount(item.getDiscount());
            pd.setSpecialPrice(item.getProductPrice());
            pd.setCondition(p.getCondition());
            pd.setActive(p.isActive());
            pd.setAcceptedOfferId(item.getAcceptedOfferId());
            if (p.getSellerStore() != null) {
                pd.setStoreId(p.getSellerStore().getPublicId());
                pd.setStoreName(p.getSellerStore().getStoreName());
            }
            products.add(pd);
        }
        dto.setProducts(products);
        return dto;
    }

    private Cart getOrCreateCurrentUserCart() {
        User user = authUtil.loggedInUser();
        Cart existing = cartRepository.findCartByUserId(user.getUserId());
        if (existing != null) {
            return existing;
        }
        Cart cart = new Cart();
        cart.setUser(user);
        cart.setTotalPrice(BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP));
        return cartRepository.save(cart);
    }

    @Override
    @Transactional
    public CartDTO addProductToCart(Long productId, Integer quantity) {
        if (quantity == null || quantity <= 0) {
            throw new V1ApiException(HttpStatus.BAD_REQUEST, "INVALID_REQUEST_BODY", "Quantity must be at least 1.");
        }
        Cart cart = getOrCreateCurrentUserCart();
        Product product = productRepository.findById(productId)
                .orElseThrow(() -> new ResourceNotFoundException("Product", "productId", productId));

        if (!product.isActive()) {
            throw new V1ApiException(HttpStatus.CONFLICT, "PRODUCT_UNAVAILABLE", "This listing is no longer active.");
        }
        if (product.getUser() != null && product.getUser().getUserId().equals(cart.getUser().getUserId())) {
            throw new V1ApiException(HttpStatus.BAD_REQUEST, "SELF_PURCHASE_NOT_ALLOWED", "You cannot buy your own listing.");
        }

        CartItem existing = cartItemRepository.findCartItemByProductIdAndCartId(cart.getCartId(), productId);
        int targetQty = existing != null ? existing.getQuantity() + quantity : quantity;
        if (product.getQuantity() < targetQty) {
            throw new V1ApiException(HttpStatus.CONFLICT, "INSUFFICIENT_STOCK",
                    "Only " + product.getQuantity() + " unit(s) available for " + product.getProductName() + ".");
        }

        if (existing != null) {
            existing.setQuantity(targetQty);
            existing.setProductPrice(product.getSpecialPrice());
            existing.setDiscount(product.getDiscount());
            cartItemRepository.save(existing);
        } else {
            CartItem item = new CartItem();
            item.setCart(cart);
            item.setProduct(product);
            item.setQuantity(targetQty);
            item.setDiscount(product.getDiscount());
            item.setProductPrice(product.getSpecialPrice());
            cart.getCartItems().add(item);
            cartItemRepository.save(item);
        }

        recalculateTotal(cart);
        cartRepository.save(cart);
        return toCartDto(cart);
    }

    @Override
    @Transactional(readOnly = true)
    public List<CartDTO> getAllCarts() {
        return cartRepository.findAll().stream().map(this::toCartDto).toList();
    }

    @Override
    @Transactional
    public CartDTO getCart(String emailId, Long cartId) {
        Cart cart = cartRepository.findCartByEmailAndCartId(emailId, cartId);
        if (cart == null) {
            throw new ResourceNotFoundException("Cart", "cartId", cartId);
        }
        return toCartDto(cart);
    }

    @Transactional
    public CartDTO getMyCart() {
        Cart cart = getOrCreateCurrentUserCart();
        return toCartDto(cart);
    }

    @Override
    @Transactional
    public CartDTO updateProductQuantityInCart(Long productId, Integer delta) {
        Cart cart = getOrCreateCurrentUserCart();
        Product product = productRepository.findById(productId)
                .orElseThrow(() -> new ResourceNotFoundException("Product", "productId", productId));

        CartItem cartItem = cartItemRepository.findCartItemByProductIdAndCartId(cart.getCartId(), productId);
        if (cartItem == null) {
            throw new ResourceNotFoundException("CartItem", "productId", productId);
        }

        int newQuantity = cartItem.getQuantity() + delta;
        if (newQuantity < 0) {
            throw new V1ApiException(HttpStatus.BAD_REQUEST, "INVALID_REQUEST_BODY", "Quantity cannot be negative.");
        }
        if (newQuantity > 0 && product.getQuantity() < newQuantity) {
            throw new V1ApiException(HttpStatus.CONFLICT, "INSUFFICIENT_STOCK",
                    "Requested quantity exceeds available stock (" + product.getQuantity() + ").");
        }

        if (newQuantity == 0) {
            cart.getCartItems().removeIf(ci -> ci.getCartItemId().equals(cartItem.getCartItemId()));
            cartItemRepository.delete(cartItem);
        } else {
            cartItem.setQuantity(newQuantity);
            if (cartItem.getAcceptedOfferId() == null) {
                cartItem.setProductPrice(product.getSpecialPrice());
                cartItem.setDiscount(product.getDiscount());
            }
            cartItemRepository.save(cartItem);
        }

        recalculateTotal(cart);
        cartRepository.save(cart);
        return toCartDto(cart);
    }

    @Override
    @Transactional
    public String deleteProductFromCart(Long cartId, Long productId) {
        User user = authUtil.loggedInUser();
        Cart cart = cartRepository.findById(cartId)
                .orElseThrow(() -> new ResourceNotFoundException("Cart", "cartId", cartId));
        if (!authUtil.isAdmin() && !cart.getUser().getUserId().equals(user.getUserId())) {
            throw new ResourceNotFoundException("Cart", "cartId", cartId);
        }

        CartItem cartItem = cartItemRepository.findCartItemByProductIdAndCartId(cartId, productId);
        if (cartItem == null) {
            throw new ResourceNotFoundException("Product", "productId", productId);
        }

        String name = cartItem.getProduct().getProductName();
        cart.getCartItems().removeIf(ci -> ci.getCartItemId().equals(cartItem.getCartItemId()));
        cartItemRepository.delete(cartItem);
        recalculateTotal(cart);
        cartRepository.save(cart);
        return "Product " + name + " removed from the cart.";
    }

    @Override
    @Transactional
    public void updateProductInCarts(Long cartId, Long productId) {
        Cart cart = cartRepository.findById(cartId).orElse(null);
        Product product = productRepository.findById(productId).orElse(null);
        if (cart == null || product == null) return;

        CartItem cartItem = cartItemRepository.findCartItemByProductIdAndCartId(cartId, productId);
        if (cartItem == null) return;

        if (cartItem.getAcceptedOfferId() == null) {
            cartItem.setProductPrice(product.getSpecialPrice());
            cartItem.setDiscount(product.getDiscount());
            cartItemRepository.save(cartItem);
        }
        recalculateTotal(cart);
        cartRepository.save(cart);
    }

    @Override
    @Transactional
    public String createOrUpdateCartWithItems(List<CartItemDTO> cartItems) {
        Cart existingCart = getOrCreateCurrentUserCart();
        existingCart.getCartItems().clear();
        cartRepository.saveAndFlush(existingCart);

        for (CartItemDTO dto : cartItems) {
            if (dto.getProductId() == null || dto.getQuantity() == null || dto.getQuantity() <= 0) {
                throw new V1ApiException(HttpStatus.BAD_REQUEST, "INVALID_REQUEST_BODY", "Each cart item must specify a valid productId and positive quantity.");
            }
            Product product = productRepository.findById(dto.getProductId())
                    .orElseThrow(() -> new ResourceNotFoundException("Product", "productId", dto.getProductId()));
            if (!product.isActive()) {
                throw new V1ApiException(HttpStatus.CONFLICT, "PRODUCT_UNAVAILABLE", "Product " + product.getProductName() + " is not active.");
            }
            if (product.getUser() != null && product.getUser().getUserId().equals(existingCart.getUser().getUserId())) {
                throw new V1ApiException(HttpStatus.BAD_REQUEST, "SELF_PURCHASE_NOT_ALLOWED", "You cannot buy your own listing.");
            }
            if (product.getQuantity() < dto.getQuantity()) {
                throw new V1ApiException(HttpStatus.CONFLICT, "INSUFFICIENT_STOCK",
                        "Insufficient stock for " + product.getProductName());
            }

            BigDecimal unitPrice = product.getSpecialPrice();
            Long verifiedOfferId = null;
            if (dto.getAcceptedOfferId() != null) {
                Offer offer = offerRepository.findById(dto.getAcceptedOfferId()).orElse(null);
                if (offer != null
                        && offer.getBuyer().getUserId().equals(existingCart.getUser().getUserId())
                        && offer.getProduct().getProductId().equals(product.getProductId())
                        && (offer.getStatus() == OfferStatus.ACCEPTED || offer.getStatus() == OfferStatus.CONVERTED_TO_CART)) {
                    unitPrice = offer.getCounterUnitPrice() != null ? offer.getCounterUnitPrice() : offer.getOfferedUnitPrice();
                    verifiedOfferId = offer.getId();
                }
            }

            CartItem cartItem = new CartItem();
            cartItem.setCart(existingCart);
            cartItem.setProduct(product);
            cartItem.setQuantity(dto.getQuantity());
            cartItem.setProductPrice(unitPrice);
            cartItem.setDiscount(product.getDiscount());
            cartItem.setAcceptedOfferId(verifiedOfferId);
            existingCart.getCartItems().add(cartItem);
        }

        recalculateTotal(existingCart);
        cartRepository.save(existingCart);
        return "Cart synchronized successfully";
    }
}
