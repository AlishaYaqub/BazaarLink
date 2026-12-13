package com.ecommerce.project.service;

import com.ecommerce.project.config.AppClock;
import com.ecommerce.project.exceptions.APIException;
import com.ecommerce.project.exceptions.ResourceNotFoundException;
import com.ecommerce.project.exceptions.V1ApiException;
import com.ecommerce.project.model.*;
import com.ecommerce.project.payload.CartDTO;
import com.ecommerce.project.payload.ProductDTO;
import com.ecommerce.project.payload.ProductResponse;
import com.ecommerce.project.repositories.*;
import com.ecommerce.project.util.AuthUtil;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;
import java.util.Locale;

@Service
public class ProductServiceImpl implements ProductService {

    @Autowired
    private CartRepository cartRepository;

    @Autowired
    private CartService cartService;

    @Autowired
    private ProductRepository productRepository;

    @Autowired
    private CategoryRepository categoryRepository;

    @Autowired
    private SellerStoreRepository sellerStoreRepository;

    @Autowired
    private OrderItemRepository orderItemRepository;

    @Autowired
    private FileService fileService;

    @Autowired
    private IdGeneratorService idGeneratorService;

    @Autowired
    private AuditService auditService;

    @Autowired
    private NotificationService notificationService;

    @Autowired
    private AuthUtil authUtil;

    @Autowired
    private AppClock appClock;

    @Value("${project.image}")
    private String path;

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

    private BigDecimal computeSpecialPrice(BigDecimal price, BigDecimal discount) {
        BigDecimal safePrice = price != null ? price.setScale(2, RoundingMode.HALF_UP) : BigDecimal.ZERO;
        BigDecimal safeDiscount = discount != null ? discount.setScale(2, RoundingMode.HALF_UP) : BigDecimal.ZERO;
        if (safeDiscount.compareTo(BigDecimal.ZERO) < 0) safeDiscount = BigDecimal.ZERO;
        if (safeDiscount.compareTo(new BigDecimal("90.00")) > 0) safeDiscount = new BigDecimal("90.00");
        BigDecimal factor = BigDecimal.ONE.subtract(safeDiscount.divide(new BigDecimal("100"), 6, RoundingMode.HALF_UP));
        return safePrice.multiply(factor).setScale(2, RoundingMode.HALF_UP);
    }

    public ProductDTO toDto(Product p) {
        ProductDTO dto = new ProductDTO();
        dto.setProductId(p.getProductId());
        dto.setPublicId(p.getPublicId());
        dto.setProductName(p.getProductName());
        dto.setImage(constructImageUrl(p.getImage()));
        dto.setDescription(p.getDescription());
        dto.setQuantity(p.getQuantity());
        dto.setAvailableStock(p.getQuantity());
        dto.setPrice(p.getPrice());
        dto.setDiscount(p.getDiscount());
        dto.setSpecialPrice(p.getSpecialPrice());
        dto.setCondition(p.getCondition());
        dto.setActive(p.isActive());
        dto.setFeatured(p.isFeatured());
        dto.setModerationReason(p.getModerationReason());
        if (p.getCategory() != null) {
            dto.setCategoryId(p.getCategory().getCategoryId());
            dto.setCategoryName(p.getCategory().getCategoryName());
        }
        if (p.getSellerStore() != null) {
            dto.setStoreId(p.getSellerStore().getPublicId());
            dto.setStoreName(p.getSellerStore().getStoreName());
            dto.setStoreCity(p.getSellerStore().getCity());
        }
        if (p.getUser() != null) {
            dto.setSellerUsername(p.getUser().getUserName());
        }
        return dto;
    }

    private ProductResponse toProductResponse(Page<Product> pageProducts) {
        List<ProductDTO> dtos = pageProducts.getContent().stream().map(this::toDto).toList();
        ProductResponse res = new ProductResponse();
        res.setContent(dtos);
        res.setPageNumber(pageProducts.getNumber());
        res.setPageSize(pageProducts.getSize());
        res.setTotalElements(pageProducts.getTotalElements());
        res.setTotalPages(pageProducts.getTotalPages());
        res.setLastPage(pageProducts.isLast());
        return res;
    }

    private Sort buildSort(String sortBy, String sortOrder) {
        String resolvedField = switch (sortBy == null ? "" : sortBy) {
            case "price", "specialPrice" -> "specialPrice";
            case "relevance", "newest", "createdAt" -> "createdAt";
            case "productName" -> "productName";
            default -> "productId";
        };
        return "desc".equalsIgnoreCase(sortOrder)
                ? Sort.by(resolvedField).descending()
                : Sort.by(resolvedField).ascending();
    }

    private void assertSellerOwnsProductIfSeller(Product product) {
        if (!authUtil.isAdmin()) {
            User seller = authUtil.loggedInUser();
            if (product.getUser() == null || !product.getUser().getUserId().equals(seller.getUserId())) {
                throw new V1ApiException(HttpStatus.FORBIDDEN, "FORBIDDEN", "You are not allowed to modify another seller's listing.");
            }
        }
    }

    @Override
    @Transactional
    public ProductDTO addProduct(Long categoryId, ProductDTO productDTO) {
        Category category = categoryRepository.findById(categoryId)
                .orElseThrow(() -> new ResourceNotFoundException("Category", "categoryId", categoryId));

        User actor = authUtil.loggedInUser();
        SellerStore store = actor.getSellerStore();
        if (store == null && productDTO.getStoreId() != null && authUtil.isAdmin()) {
            store = sellerStoreRepository.findByPublicId(productDTO.getStoreId())
                    .orElseThrow(() -> new ResourceNotFoundException("SellerStore", "storeId", productDTO.getStoreId()));
        }
        if (store == null) {
            throw new V1ApiException(HttpStatus.BAD_REQUEST, "INVALID_REQUEST_BODY", "A seller store is required to list products.");
        }

        Product product = new Product();
        product.setPublicId(idGeneratorService.nextProductId());
        product.setProductName(productDTO.getProductName().trim());
        product.setDescription(productDTO.getDescription().trim());
        product.setQuantity(productDTO.getQuantity() != null ? Math.max(0, productDTO.getQuantity()) : 1);
        BigDecimal price = productDTO.getPrice() != null ? productDTO.getPrice().setScale(2, RoundingMode.HALF_UP) : BigDecimal.ZERO;
        BigDecimal discount = productDTO.getDiscount() != null ? productDTO.getDiscount().setScale(2, RoundingMode.HALF_UP) : BigDecimal.ZERO;
        product.setPrice(price);
        product.setDiscount(discount);
        product.setSpecialPrice(computeSpecialPrice(price, discount));
        product.setCondition(productDTO.getCondition() != null ? productDTO.getCondition() : ProductCondition.NEW);
        product.setActive(true);
        product.setFeatured(Boolean.TRUE.equals(productDTO.getFeatured()));
        product.setImage(productDTO.getImage() != null && !productDTO.getImage().isBlank() ? productDTO.getImage() : "default.png");
        product.setCategory(category);
        product.setUser(store.getOwner());
        product.setSellerStore(store);
        product.setCreatedAt(appClock.now());
        product.setUpdatedAt(appClock.now());

        Product saved = productRepository.save(product);
        auditService.record("PRODUCT_CREATED", "PRODUCT", saved.getPublicId(), "SUCCESS", "Created listing " + saved.getProductName());
        return toDto(saved);
    }

    @Override
    @Transactional(readOnly = true)
    public ProductResponse getAllProducts(Integer pageNumber, Integer pageSize, String sortBy, String sortOrder,
                                          String keyword, String category, ProductCondition condition,
                                          BigDecimal minPrice, BigDecimal maxPrice, String storeId, Boolean featured) {
        Pageable pageDetails = PageRequest.of(
                Math.max(0, pageNumber),
                Math.min(100, Math.max(1, pageSize)),
                buildSort(sortBy, sortOrder)
        );

        Specification<Product> spec = (root, query, cb) -> cb.isTrue(root.get("active"));

        if (keyword != null && !keyword.isBlank()) {
            String pattern = "%" + keyword.trim().toLowerCase(Locale.ROOT) + "%";
            spec = spec.and((root, query, cb) -> cb.or(
                    cb.like(cb.lower(root.get("productName")), pattern),
                    cb.like(cb.lower(root.get("description")), pattern)
            ));
        }
        if (category != null && !category.isBlank() && !"all".equalsIgnoreCase(category)) {
            String catLower = category.trim().toLowerCase(Locale.ROOT);
            spec = spec.and((root, query, cb) -> cb.equal(cb.lower(root.get("category").get("categoryName")), catLower));
        }
        if (condition != null) {
            spec = spec.and((root, query, cb) -> cb.equal(root.get("condition"), condition));
        }
        if (minPrice != null) {
            spec = spec.and((root, query, cb) -> cb.greaterThanOrEqualTo(root.get("specialPrice"), minPrice));
        }
        if (maxPrice != null) {
            spec = spec.and((root, query, cb) -> cb.lessThanOrEqualTo(root.get("specialPrice"), maxPrice));
        }
        if (storeId != null && !storeId.isBlank()) {
            spec = spec.and((root, query, cb) -> cb.equal(root.get("sellerStore").get("publicId"), storeId.trim()));
        }
        if (Boolean.TRUE.equals(featured)) {
            spec = spec.and((root, query, cb) -> cb.isTrue(root.get("featured")));
        }

        Page<Product> pageProducts = productRepository.findAll(spec, pageDetails);
        return toProductResponse(pageProducts);
    }

    @Override
    @Transactional(readOnly = true)
    public ProductDTO getPublicProduct(String idOrPublicId) {
        Product product = null;
        if (idOrPublicId != null && idOrPublicId.matches("^[0-9]+$")) {
            product = productRepository.findById(Long.parseLong(idOrPublicId)).orElse(null);
        }
        if (product == null) {
            product = productRepository.findByPublicId(idOrPublicId).orElse(null);
        }
        if (product == null || !product.isActive()) {
            throw new ResourceNotFoundException("Product", "productId", idOrPublicId);
        }
        return toDto(product);
    }

    @Override
    @Transactional(readOnly = true)
    public ProductResponse getAllProductsForAdmin(Integer pageNumber, Integer pageSize, String sortBy, String sortOrder) {
        Pageable pageDetails = PageRequest.of(Math.max(0, pageNumber), Math.min(100, Math.max(1, pageSize)), buildSort(sortBy, sortOrder));
        return toProductResponse(productRepository.findAll(pageDetails));
    }

    @Override
    @Transactional(readOnly = true)
    public ProductResponse getAllProductsForSeller(Integer pageNumber, Integer pageSize, String sortBy, String sortOrder) {
        Pageable pageDetails = PageRequest.of(Math.max(0, pageNumber), Math.min(100, Math.max(1, pageSize)), buildSort(sortBy, sortOrder));
        User user = authUtil.loggedInUser();
        return toProductResponse(productRepository.findByUser(user, pageDetails));
    }

    @Override
    @Transactional(readOnly = true)
    public ProductResponse searchByCategory(Long categoryId, Integer pageNumber, Integer pageSize, String sortBy, String sortOrder) {
        Category category = categoryRepository.findById(categoryId)
                .orElseThrow(() -> new ResourceNotFoundException("Category", "categoryId", categoryId));
        Pageable pageDetails = PageRequest.of(Math.max(0, pageNumber), Math.min(100, Math.max(1, pageSize)), buildSort(sortBy, sortOrder));
        return toProductResponse(productRepository.findByCategoryAndActiveTrue(category, pageDetails));
    }

    @Override
    @Transactional(readOnly = true)
    public ProductResponse searchProductByKeyword(String keyword, Integer pageNumber, Integer pageSize, String sortBy, String sortOrder) {
        Pageable pageDetails = PageRequest.of(Math.max(0, pageNumber), Math.min(100, Math.max(1, pageSize)), buildSort(sortBy, sortOrder));
        return toProductResponse(productRepository.findByProductNameContainingIgnoreCaseAndActiveTrue(keyword, pageDetails));
    }

    @Override
    @Transactional
    public ProductDTO updateProduct(Long productId, ProductDTO productDTO) {
        Product productFromDb = productRepository.findById(productId)
                .orElseThrow(() -> new ResourceNotFoundException("Product", "productId", productId));

        assertSellerOwnsProductIfSeller(productFromDb);

        productFromDb.setProductName(productDTO.getProductName().trim());
        productFromDb.setDescription(productDTO.getDescription().trim());
        productFromDb.setQuantity(productDTO.getQuantity() != null ? Math.max(0, productDTO.getQuantity()) : productFromDb.getQuantity());
        BigDecimal price = productDTO.getPrice() != null ? productDTO.getPrice().setScale(2, RoundingMode.HALF_UP) : productFromDb.getPrice();
        BigDecimal discount = productDTO.getDiscount() != null ? productDTO.getDiscount().setScale(2, RoundingMode.HALF_UP) : BigDecimal.ZERO;
        productFromDb.setPrice(price);
        productFromDb.setDiscount(discount);
        productFromDb.setSpecialPrice(computeSpecialPrice(price, discount));
        if (productDTO.getCondition() != null) {
            productFromDb.setCondition(productDTO.getCondition());
        }
        if (productDTO.getFeatured() != null) {
            productFromDb.setFeatured(productDTO.getFeatured());
        }
        if (productDTO.getActive() != null) {
            productFromDb.setActive(productDTO.getActive());
        }
        if (productDTO.getCategoryId() != null) {
            Category cat = categoryRepository.findById(productDTO.getCategoryId())
                    .orElseThrow(() -> new ResourceNotFoundException("Category", "categoryId", productDTO.getCategoryId()));
            productFromDb.setCategory(cat);
        }
        productFromDb.setUpdatedAt(appClock.now());

        Product savedProduct = productRepository.save(productFromDb);
        List<Cart> carts = cartRepository.findCartsByProductId(productId);
        for (Cart cart : carts) {
            cartService.updateProductInCarts(cart.getCartId(), productId);
        }
        auditService.record("PRODUCT_UPDATED", "PRODUCT", savedProduct.getPublicId(), "SUCCESS", "Updated listing");
        return toDto(savedProduct);
    }

    @Override
    @Transactional
    public ProductDTO deleteProduct(Long productId) {
        Product product = productRepository.findById(productId)
                .orElseThrow(() -> new ResourceNotFoundException("Product", "productId", productId));

        assertSellerOwnsProductIfSeller(product);

        List<Cart> carts = cartRepository.findCartsByProductId(productId);
        carts.forEach(cart -> cartService.deleteProductFromCart(cart.getCartId(), productId));

        ProductDTO dto = toDto(product);
        if (orderItemRepository.existsByProductProductId(productId)) {
            product.setActive(false);
            product.setModerationReason("Deactivated by seller/admin (preserved for existing orders)");
            product.setUpdatedAt(appClock.now());
            productRepository.save(product);
            dto.setActive(false);
            auditService.record("PRODUCT_DEACTIVATED", "PRODUCT", product.getPublicId(), "SUCCESS", "Soft-deactivated listing with order history");
        } else {
            productRepository.delete(product);
            auditService.record("PRODUCT_DELETED", "PRODUCT", product.getPublicId(), "SUCCESS", "Deleted listing");
        }
        return dto;
    }

    @Override
    @Transactional
    public ProductDTO updateProductImage(Long productId, MultipartFile image) throws IOException {
        Product productFromDb = productRepository.findById(productId)
                .orElseThrow(() -> new ResourceNotFoundException("Product", "productId", productId));

        assertSellerOwnsProductIfSeller(productFromDb);

        String fileName = fileService.uploadImage(path, image);
        productFromDb.setImage(fileName);
        productFromDb.setUpdatedAt(appClock.now());

        Product updatedProduct = productRepository.save(productFromDb);
        auditService.record("PRODUCT_IMAGE_UPDATED", "PRODUCT", updatedProduct.getPublicId(), "SUCCESS", fileName);
        return toDto(updatedProduct);
    }

    @Override
    @Transactional
    public ProductDTO updateProductStatus(Long productId, boolean active, String reason, boolean adminAction) {
        Product product = productRepository.findById(productId)
                .orElseThrow(() -> new ResourceNotFoundException("Product", "productId", productId));
        if (!adminAction) {
            assertSellerOwnsProductIfSeller(product);
        }
        product.setActive(active);
        product.setModerationReason(reason);
        product.setUpdatedAt(appClock.now());
        Product saved = productRepository.save(product);

        if (adminAction && product.getUser() != null) {
            notificationService.notifyUser(
                    product.getUser().getUserId(),
                    active ? "Listing Reactivated" : "Listing Moderated",
                    active
                            ? "Your product '" + product.getProductName() + "' is active again."
                            : "Your product '" + product.getProductName() + "' was hidden by moderation: " + (reason != null ? reason : "Policy review"),
                    "SYSTEM",
                    product.getPublicId()
            );
        }
        auditService.record(adminAction ? "PRODUCT_MODERATED" : "PRODUCT_STATUS_CHANGED",
                "PRODUCT", product.getPublicId(), "SUCCESS", "active=" + active + (reason != null ? " reason=" + reason : ""));
        return toDto(saved);
    }
}
