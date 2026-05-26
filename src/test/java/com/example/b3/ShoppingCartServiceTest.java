package com.example.b3;

import com.example.b3.ShoppingCartService.CartItem;
import com.example.b3.ShoppingCartService.Product;
import com.example.b3.ShoppingCartService.ShoppingCart;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ShoppingCartServiceTest {

    @Mock
    private ShoppingCartService.ProductRepository productRepository;

    @Mock
    private ShoppingCartService.CartRepository cartRepository;

    @InjectMocks
    private ShoppingCartService shoppingCartService;

    @Test
    void shouldCreateNewCartAndAddProduct_WhenCartDoesNotExist() {
        Product product = new Product("P1", 100.0, 50);
        when(productRepository.findById("P1")).thenReturn(Optional.of(product));
        when(cartRepository.findByUserId("U1")).thenReturn(Optional.empty());

        shoppingCartService.addProductToCart("U1", "P1", 2);

        ArgumentCaptor<ShoppingCart> cartCaptor = ArgumentCaptor.forClass(ShoppingCart.class);
        verify(cartRepository).save(cartCaptor.capture());

        ShoppingCart savedCart = cartCaptor.getValue();
        assertThat(savedCart.getUserId()).isEqualTo("U1");
        assertThat(savedCart.getItems()).hasSize(1);
        assertThat(savedCart.getItems().get(0).getQuantity()).isEqualTo(2);
    }

    @Test
    void shouldAddProductToExistingCart_WhenSufficientStock() {
        Product product = new Product("P1", 100.0, 50);
        ShoppingCart cart = new ShoppingCart("U1");
        when(productRepository.findById("P1")).thenReturn(Optional.of(product));
        when(cartRepository.findByUserId("U1")).thenReturn(Optional.of(cart));

        shoppingCartService.addProductToCart("U1", "P1", 5);

        verify(cartRepository).save(cart);
        assertThat(cart.getItems()).hasSize(1);
        assertThat(cart.getItems().get(0).getQuantity()).isEqualTo(5);
    }

    @Test
    void shouldThrowException_WhenAddingProductWithInsufficientStock() {
        Product product = new Product("P1", 100.0, 3);
        when(productRepository.findById("P1")).thenReturn(Optional.of(product));

        assertThatThrownBy(() -> shoppingCartService.addProductToCart("U1", "P1", 5))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("Not enough stock");

        verify(cartRepository, never()).save(any());
    }

    @Test
    void shouldThrowException_WhenAddingProductThatDoesNotExist() {
        when(productRepository.findById("P-GHOST")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> shoppingCartService.addProductToCart("U1", "P-GHOST", 1))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("Product not found");
    }

    @Test
    void shouldThrowException_WhenAddingZeroOrNegativeQuantity() {
        assertThatThrownBy(() -> shoppingCartService.addProductToCart("U1", "P1", 0))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("Quantity must be positive");
    }

    @Test
    void shouldUpdateQuantityAndPrice_WhenSufficientStock() {
        Product product = new Product("P1", 120.0, 20);
        ShoppingCart cart = new ShoppingCart("U1");
        cart.getItems().add(new CartItem("P1", 2, 100.0));
        when(productRepository.findById("P1")).thenReturn(Optional.of(product));
        when(cartRepository.findByUserId("U1")).thenReturn(Optional.of(cart));

        shoppingCartService.updateProductQuantity("U1", "P1", 5);

        verify(cartRepository).save(cart);
        assertThat(cart.getItems().get(0).getQuantity()).isEqualTo(5);
        assertThat(cart.getItems().get(0).getPrice()).isEqualTo(120.0);
    }

    @Test
    void shouldThrowException_WhenUpdatingQuantityExceedsNewStockAfterAnotherUserBought() {
        Product productWithReducedStock = new Product("P1", 100.0, 5);
        ShoppingCart cart = new ShoppingCart("U1");
        cart.getItems().add(new CartItem("P1", 5, 100.0));
        when(cartRepository.findByUserId("U1")).thenReturn(Optional.of(cart));
        when(productRepository.findById("P1")).thenReturn(Optional.of(productWithReducedStock));

        assertThatThrownBy(() -> shoppingCartService.updateProductQuantity("U1", "P1", 7))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("Not enough stock");
    }

    @Test
    void shouldThrowException_WhenUpdatingNegativeQuantity() {
        assertThatThrownBy(() -> shoppingCartService.updateProductQuantity("U1", "P1", -2))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("Quantity must be positive");
    }

    @Test
    void shouldRemoveProductFromCart_WhenExists() {
        ShoppingCart cart = new ShoppingCart("U1");
        cart.getItems().add(new CartItem("P1", 2, 100.0));
        when(cartRepository.findByUserId("U1")).thenReturn(Optional.of(cart));

        shoppingCartService.removeProductFromCart("U1", "P1");

        verify(cartRepository).save(cart);
        assertThat(cart.getItems()).isEmpty();
    }

    @Test
    void shouldRemoveProductSafely_EvenIfProductIsDeletedFromSystem() {
        ShoppingCart cart = new ShoppingCart("U1");
        cart.getItems().add(new CartItem("P-DELETED", 2, 100.0));
        when(cartRepository.findByUserId("U1")).thenReturn(Optional.of(cart));

        shoppingCartService.removeProductFromCart("U1", "P-DELETED");

        ArgumentCaptor<ShoppingCart> cartCaptor = ArgumentCaptor.forClass(ShoppingCart.class);
        verify(cartRepository).save(cartCaptor.capture());
        assertThat(cartCaptor.getValue().getItems()).isEmpty();
    }
}