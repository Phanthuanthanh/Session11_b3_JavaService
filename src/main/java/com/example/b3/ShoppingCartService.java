package com.example.b3;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class ShoppingCartService {

    private final ProductRepository productRepository;
    private final CartRepository cartRepository;

    public ShoppingCartService(ProductRepository productRepository, CartRepository cartRepository) {
        this.productRepository = productRepository;
        this.cartRepository = cartRepository;
    }

    public void addProductToCart(String userId, String productId, int quantity) {
        if (quantity <= 0) {
            throw new IllegalArgumentException("Quantity must be positive");
        }

        Product product = productRepository.findById(productId)
                .orElseThrow(() -> new IllegalArgumentException("Product not found"));

        if (product.getStockQuantity() < quantity) {
            throw new IllegalArgumentException("Not enough stock");
        }

        ShoppingCart cart = cartRepository.findByUserId(userId)
                .orElse(new ShoppingCart(userId));

        Optional<CartItem> existingItem = cart.getItems().stream()
                .filter(item -> item.getProductId().equals(productId))
                .findFirst();

        if (existingItem.isPresent()) {
            int newQuantity = existingItem.get().getQuantity() + quantity;
            if (product.getStockQuantity() < newQuantity) {
                throw new IllegalArgumentException("Not enough stock");
            }
            existingItem.get().setQuantity(newQuantity);
            existingItem.get().setPrice(product.getPrice());
        } else {
            cart.getItems().add(new CartItem(productId, quantity, product.getPrice()));
        }

        cartRepository.save(cart);
    }

    public void updateProductQuantity(String userId, String productId, int newQuantity) {
        if (newQuantity <= 0) {
            throw new IllegalArgumentException("Quantity must be positive");
        }

        ShoppingCart cart = cartRepository.findByUserId(userId)
                .orElseThrow(() -> new IllegalArgumentException("Cart not found"));

        Product product = productRepository.findById(productId)
                .orElseThrow(() -> new IllegalArgumentException("Product not found"));

        if (product.getStockQuantity() < newQuantity) {
            throw new IllegalArgumentException("Not enough stock");
        }

        CartItem item = cart.getItems().stream()
                .filter(i -> i.getProductId().equals(productId))
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException("Product not in cart"));

        item.setQuantity(newQuantity);
        item.setPrice(product.getPrice());

        cartRepository.save(cart);
    }

    public void removeProductFromCart(String userId, String productId) {
        ShoppingCart cart = cartRepository.findByUserId(userId)
                .orElseThrow(() -> new IllegalArgumentException("Cart not found"));

        cart.getItems().removeIf(item -> item.getProductId().equals(productId));
        cartRepository.save(cart);
    }

    public static class Product {
        private String id;
        private double price;
        private int stockQuantity;

        public Product(String id, double price, int stockQuantity) {
            this.id = id;
            this.price = price;
            this.stockQuantity = stockQuantity;
        }

        public String getId() { return id; }
        public double getPrice() { return price; }
        public int getStockQuantity() { return stockQuantity; }
    }

    public static class CartItem {
        private String productId;
        private int quantity;
        private double price;

        public CartItem(String productId, int quantity, double price) {
            this.productId = productId;
            this.quantity = quantity;
            this.price = price;
        }

        public String getProductId() { return productId; }
        public int getQuantity() { return quantity; }
        public void setQuantity(int quantity) { this.quantity = quantity; }
        public double getPrice() { return price; }
        public void setPrice(double price) { this.price = price; }
    }

    public static class ShoppingCart {
        private String userId;
        private List<CartItem> items;

        public ShoppingCart(String userId) {
            this.userId = userId;
            this.items = new ArrayList<>();
        }

        public String getUserId() { return userId; }
        public List<CartItem> getItems() { return items; }
    }

    public interface ProductRepository {
        Optional<Product> findById(String id);
    }

    public interface CartRepository {
        Optional<ShoppingCart> findByUserId(String userId);
        ShoppingCart save(ShoppingCart cart);
    }
}