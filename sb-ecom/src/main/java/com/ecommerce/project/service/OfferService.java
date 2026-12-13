package com.ecommerce.project.service;

import com.ecommerce.project.config.AppClock;
import com.ecommerce.project.exceptions.V1ApiException;
import com.ecommerce.project.model.*;
import com.ecommerce.project.repositories.*;
import com.ecommerce.project.util.AuthUtil;
import com.ecommerce.project.util.StrictJsonParser;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
public class OfferService {

    @Autowired
    private OfferRepository offerRepository;

    @Autowired
    private ProductRepository productRepository;

    @Autowired
    private CartRepository cartRepository;

    @Autowired
    private CartItemRepository cartItemRepository;

    @Autowired
    private IdGeneratorService idGeneratorService;

    @Autowired
    private NotificationService notificationService;

    @Autowired
    private AuditService auditService;

    @Autowired
    private AuthUtil authUtil;

    @Autowired
    private AppClock appClock;

    public Map<String, Object> toDto(Offer o) {
        Map<String, Object> map = new LinkedHashMap<>();
        map.put("offerId", o.getPublicId());
        map.put("productId", o.getProduct().getProductId());
        map.put("productPublicId", o.getProduct().getPublicId());
        map.put("productName", o.getProduct().getProductName());
        map.put("storeId", o.getStore().getPublicId());
        map.put("storeName", o.getStore().getStoreName());
        map.put("buyerUsername", o.getBuyer().getUserName());
        map.put("quantity", o.getQuantity());
        map.put("listedUnitPrice", StrictJsonParser.moneyString(o.getListedUnitPrice()));
        map.put("offeredUnitPrice", StrictJsonParser.moneyString(o.getOfferedUnitPrice()));
        map.put("counterUnitPrice", o.getCounterUnitPrice() != null ? StrictJsonParser.moneyString(o.getCounterUnitPrice()) : null);
        BigDecimal effectivePrice = o.getCounterUnitPrice() != null ? o.getCounterUnitPrice() : o.getOfferedUnitPrice();
        map.put("agreedUnitPrice", StrictJsonParser.moneyString(effectivePrice));
        map.put("currency", "PKR");
        map.put("buyerMessage", o.getBuyerMessage());
        map.put("sellerNote", o.getSellerNote());
        map.put("status", o.getStatus().name());
        map.put("expiresAt", StrictJsonParser.utcIso(o.getExpiresAt()));
        map.put("createdAt", StrictJsonParser.utcIso(o.getCreatedAt()));
        map.put("updatedAt", StrictJsonParser.utcIso(o.getUpdatedAt()));
        return map;
    }

    @Transactional
    public Map<String, Object> createOffer(Long productId, BigDecimal offeredPrice, Integer quantity, String message) {
        if (!authUtil.isCustomerOnly()) {
            throw new V1ApiException(HttpStatus.FORBIDDEN, "FORBIDDEN", "Only buyers can submit price offers.");
        }
        if (offeredPrice == null || offeredPrice.compareTo(BigDecimal.ONE) < 0) {
            throw new V1ApiException(HttpStatus.BAD_REQUEST, "INVALID_REQUEST_BODY", "Offered price must be at least PKR 1.00.");
        }
        int qty = quantity != null ? quantity : 1;
        if (qty < 1) {
            throw new V1ApiException(HttpStatus.BAD_REQUEST, "INVALID_REQUEST_BODY", "Quantity must be at least 1.");
        }

        Product product = productRepository.findById(productId)
                .orElseThrow(() -> new V1ApiException(HttpStatus.NOT_FOUND, "PRODUCT_NOT_FOUND", "Product not found."));
        if (!product.isActive() || product.getQuantity() < qty) {
            throw new V1ApiException(HttpStatus.CONFLICT, "INSUFFICIENT_STOCK", "Product is unavailable in the requested quantity.");
        }

        User buyer = authUtil.loggedInUser();
        if (product.getUser() != null && product.getUser().getUserId().equals(buyer.getUserId())) {
            throw new V1ApiException(HttpStatus.BAD_REQUEST, "SELF_OFFER_NOT_ALLOWED", "You cannot make an offer on your own listing.");
        }

        Instant now = appClock.now();
        Offer offer = new Offer();
        offer.setPublicId(idGeneratorService.nextOfferId());
        offer.setProduct(product);
        offer.setStore(product.getSellerStore());
        offer.setBuyer(buyer);
        offer.setQuantity(qty);
        offer.setListedUnitPrice(product.getSpecialPrice().setScale(2, RoundingMode.HALF_UP));
        offer.setOfferedUnitPrice(offeredPrice.setScale(2, RoundingMode.HALF_UP));
        offer.setBuyerMessage(message != null ? message.trim() : null);
        offer.setStatus(OfferStatus.PENDING);
        offer.setExpiresAt(now.plus(48, ChronoUnit.HOURS));
        offer.setCreatedAt(now);
        offer.setUpdatedAt(now);

        Offer saved = offerRepository.save(offer);
        if (product.getUser() != null) {
            notificationService.notifyUser(
                    product.getUser().getUserId(),
                    "New C2C Price Offer (" + saved.getPublicId() + ")",
                    buyer.getUserName() + " offered PKR " + StrictJsonParser.moneyString(saved.getOfferedUnitPrice())
                            + " x" + qty + " for " + product.getProductName() + ".",
                    "OFFER",
                    saved.getPublicId()
            );
        }
        auditService.record("OFFER_CREATED", "OFFER", saved.getPublicId(), "SUCCESS",
                "offered=" + StrictJsonParser.moneyString(saved.getOfferedUnitPrice()) + " PKR");
        return toDto(saved);
    }

    @Transactional(readOnly = true)
    public List<Map<String, Object>> listMyBuyerOffers() {
        if (!authUtil.isCustomerOnly()) {
            throw new V1ApiException(HttpStatus.FORBIDDEN, "FORBIDDEN", "Only buyers can view buyer offers.");
        }
        return offerRepository.findByBuyerUserIdOrderByCreatedAtDesc(authUtil.loggedInUserId())
                .stream().map(this::toDto).toList();
    }

    @Transactional(readOnly = true)
    public List<Map<String, Object>> listMySellerOffers() {
        Long storeId = authUtil.loggedInStoreDbId();
        if (storeId == null && !authUtil.isAdmin()) {
            throw new V1ApiException(HttpStatus.FORBIDDEN, "FORBIDDEN", "Only sellers can view store offers.");
        }
        List<Offer> offers = authUtil.isAdmin()
                ? offerRepository.findAll()
                : offerRepository.findByStoreStoreIdOrderByCreatedAtDesc(storeId);
        return offers.stream().map(this::toDto).toList();
    }

    @Transactional
    public Map<String, Object> respondToOffer(String offerPublicId, String action, BigDecimal counterPrice, String note) {
        Offer offer = offerRepository.findWithDetailsByPublicId(offerPublicId)
                .orElseThrow(() -> new V1ApiException(HttpStatus.NOT_FOUND, "OFFER_NOT_FOUND", "Offer not found."));

        Instant now = appClock.now();
        String act = action == null ? "" : action.trim().toUpperCase();

        if (authUtil.isSeller() || authUtil.isAdmin()) {
            Long storeId = authUtil.loggedInStoreDbId();
            if (!authUtil.isAdmin() && (storeId == null || !offer.getStore().getStoreId().equals(storeId))) {
                throw new V1ApiException(HttpStatus.NOT_FOUND, "OFFER_NOT_FOUND", "Offer not found.");
            }
            if (offer.getStatus() != OfferStatus.PENDING && offer.getStatus() != OfferStatus.COUNTERED) {
                throw new V1ApiException(HttpStatus.CONFLICT, "INVALID_STATUS_TRANSITION", "Offer can no longer be updated.");
            }
            switch (act) {
                case "ACCEPT" -> {
                    offer.setStatus(OfferStatus.ACCEPTED);
                    offer.setSellerNote(note);
                    addAcceptedOfferToBuyerCart(offer);
                }
                case "COUNTER" -> {
                    if (counterPrice == null || counterPrice.compareTo(BigDecimal.ONE) < 0) {
                        throw new V1ApiException(HttpStatus.BAD_REQUEST, "INVALID_REQUEST_BODY", "Counter price must be positive.");
                    }
                    offer.setCounterUnitPrice(counterPrice.setScale(2, RoundingMode.HALF_UP));
                    offer.setStatus(OfferStatus.COUNTERED);
                    offer.setSellerNote(note);
                }
                case "REJECT" -> {
                    offer.setStatus(OfferStatus.REJECTED);
                    offer.setSellerNote(note);
                }
                default -> throw new V1ApiException(HttpStatus.BAD_REQUEST, "INVALID_REQUEST_BODY",
                        "Seller action must be ACCEPT, COUNTER, or REJECT.");
            }
            offer.setUpdatedAt(now);
            offerRepository.save(offer);
            notificationService.notifyUser(
                    offer.getBuyer().getUserId(),
                    "Offer " + offer.getStatus().name() + " (" + offer.getPublicId() + ")",
                    "Seller responded to your offer on " + offer.getProduct().getProductName() + ": " + offer.getStatus().name(),
                    "OFFER",
                    offer.getPublicId()
            );
            auditService.record("OFFER_" + act, "OFFER", offer.getPublicId(), "SUCCESS", "status=" + offer.getStatus());
            return toDto(offer);
        }

        // Buyer actions: ACCEPT_COUNTER or CANCEL
        if (!offer.getBuyer().getUserId().equals(authUtil.loggedInUserId())) {
            throw new V1ApiException(HttpStatus.NOT_FOUND, "OFFER_NOT_FOUND", "Offer not found.");
        }
        if ("ACCEPT_COUNTER".equals(act)) {
            if (offer.getStatus() != OfferStatus.COUNTERED) {
                throw new V1ApiException(HttpStatus.CONFLICT, "INVALID_STATUS_TRANSITION", "Offer has no active counter-offer.");
            }
            offer.setStatus(OfferStatus.ACCEPTED);
            addAcceptedOfferToBuyerCart(offer);
        } else if ("CANCEL".equals(act)) {
            if (offer.getStatus() != OfferStatus.PENDING && offer.getStatus() != OfferStatus.COUNTERED) {
                throw new V1ApiException(HttpStatus.CONFLICT, "INVALID_STATUS_TRANSITION", "Offer cannot be cancelled.");
            }
            offer.setStatus(OfferStatus.CANCELLED);
        } else {
            throw new V1ApiException(HttpStatus.BAD_REQUEST, "INVALID_REQUEST_BODY",
                    "Buyer action must be ACCEPT_COUNTER or CANCEL.");
        }
        offer.setUpdatedAt(now);
        offerRepository.save(offer);
        notificationService.notifyUser(
                offer.getStore().getOwner().getUserId(),
                "Offer " + offer.getStatus().name() + " (" + offer.getPublicId() + ")",
                offer.getBuyer().getUserName() + " updated offer " + offer.getPublicId() + " to " + offer.getStatus().name() + ".",
                "OFFER",
                offer.getPublicId()
        );
        auditService.record("OFFER_" + act, "OFFER", offer.getPublicId(), "SUCCESS", "status=" + offer.getStatus());
        return toDto(offer);
    }

    private void addAcceptedOfferToBuyerCart(Offer offer) {
        User buyer = offer.getBuyer();
        Cart cart = cartRepository.findCartByUserId(buyer.getUserId());
        if (cart == null) {
            cart = new Cart();
            cart.setUser(buyer);
            cart.setTotalPrice(BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP));
            cart = cartRepository.save(cart);
        }
        Product product = offer.getProduct();
        BigDecimal agreedPrice = (offer.getCounterUnitPrice() != null
                ? offer.getCounterUnitPrice()
                : offer.getOfferedUnitPrice()).setScale(2, RoundingMode.HALF_UP);

        CartItem existing = cartItemRepository.findCartItemByProductIdAndCartId(cart.getCartId(), product.getProductId());
        if (existing != null) {
            existing.setQuantity(Math.min(product.getQuantity(), offer.getQuantity()));
            existing.setProductPrice(agreedPrice);
            existing.setAcceptedOfferId(offer.getId());
            cartItemRepository.save(existing);
        } else {
            CartItem item = new CartItem();
            item.setCart(cart);
            item.setProduct(product);
            item.setQuantity(Math.min(product.getQuantity(), offer.getQuantity()));
            item.setDiscount(BigDecimal.ZERO);
            item.setProductPrice(agreedPrice);
            item.setAcceptedOfferId(offer.getId());
            cart.getCartItems().add(item);
            cartItemRepository.save(item);
        }
        BigDecimal total = BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
        for (CartItem ci : cart.getCartItems()) {
            total = total.add(ci.getProductPrice().multiply(BigDecimal.valueOf(ci.getQuantity())));
        }
        cart.setTotalPrice(total.setScale(2, RoundingMode.HALF_UP));
        cartRepository.save(cart);
    }
}
