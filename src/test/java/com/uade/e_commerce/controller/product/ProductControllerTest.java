package com.uade.e_commerce.controller.product;

import java.math.BigDecimal;
import static org.hamcrest.Matchers.hasSize;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.List;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import com.uade.e_commerce.exception.CategoryNotFoundException;
import com.uade.e_commerce.exception.ProductNotFoundException;
import com.uade.e_commerce.exception.ProductAccessDeniedException;
import com.uade.e_commerce.exception.ProductHasOrdersException;
import com.uade.e_commerce.model.Category;
import com.uade.e_commerce.model.Product;
import com.uade.e_commerce.model.ProductType;
import com.uade.e_commerce.model.Role;
import com.uade.e_commerce.model.User;
import com.uade.e_commerce.security.CurrentUserService;
import com.uade.e_commerce.security.JwtService;
import com.uade.e_commerce.service.CategoryService;
import com.uade.e_commerce.service.ProductService;
import org.springframework.context.annotation.Import;
import com.uade.e_commerce.security.SecurityConfig;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;

import org.junit.jupiter.api.BeforeEach;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

@WebMvcTest(ProductController.class)
@Import(SecurityConfig.class)
class ProductControllerTest {

        @Autowired
    private WebApplicationContext context;

    private MockMvc mockMvc;

    // MockMvc armado a mano con springSecurity(): aplica la SecurityConfig
    // real y hace que @WithMockUser cuente como usuario logueado.
    @BeforeEach
    void setUpMockMvc() {
        mockMvc = MockMvcBuilders
            .webAppContextSetup(context)
            .apply(springSecurity())
            .build();
    }

    @MockitoBean
    private ProductService productService;

    @MockitoBean
    private CategoryService categoryService;

    @MockitoBean
    private CurrentUserService currentUserService;

    @MockitoBean
    private JwtService jwtService;

    @MockitoBean
    private UserDetailsService userDetailsService;

    private Product buildProduct() {
        Product product = new Product();
        product.setId(1L);
        product.setName("Notebook");
        product.setDescription("desc");
        product.setPrice(new BigDecimal("100.00"));
        product.setType(ProductType.PHYSICAL);
        product.setStock(5);
        product.setCategory(new Category(1L, "Tecnología", null));
        product.setPublisher(new User(2L, "Ada", "Lovelace", "ada@test.com", "hash", "L1", null, true, Role.USER));
        return product;
    }

    @Test
    void getAllProducts_returnsList() throws Exception {
        when(productService.getAllProducts()).thenReturn(List.of(buildProduct()));

        mockMvc.perform(get("/api/products"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].name").value("Notebook"));
    }

    @Test
    void getProductsByCategory_returnsList() throws Exception {
        when(productService.getProductsByCategory(1L)).thenReturn(List.of(buildProduct()));

        mockMvc.perform(get("/api/products/category/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)));
    }

    @Test
    void getProductById_found_returnsOk() throws Exception {
        when(productService.getProductById(1L)).thenReturn(buildProduct());

        mockMvc.perform(get("/api/products/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.publisherId").value(2))
                .andExpect(jsonPath("$.publisherFirstName").value("Ada"))
                .andExpect(jsonPath("$.publisherLastName").value("Lovelace"));
    }

    @Test
    void getProductById_notFound_returns404() throws Exception {
        when(productService.getProductById(99L)).thenThrow(new ProductNotFoundException(99L));

        mockMvc.perform(get("/api/products/99"))
                .andExpect(status().isNotFound());
    }

    private final User currentUser = new User(2L, "Ada", "Lovelace", "ada@test.com", "hash", "L1", null, true, Role.USER);

    private static final String BODY =
        "{\"name\":\"Notebook\",\"price\":100.0,\"type\":\"PHYSICAL\",\"stock\":5,\"categoryId\":1}";

    @Test
    @WithMockUser
    void createProduct_anyLoggedUser_publishesAsCurrentUser() throws Exception {
        when(currentUserService.getCurrentUser()).thenReturn(currentUser);
        when(categoryService.getCategoryById(1L)).thenReturn(new Category(1L, "Tecnología", null));
        when(productService.createProduct(any(Product.class))).thenReturn(buildProduct());

        mockMvc.perform(post("/api/products")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(BODY))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Notebook"));

        // The publisher is the logged-in user, not something sent by the client.
        verify(productService).createProduct(org.mockito.ArgumentMatchers.argThat(
            product -> product.getPublisher() == currentUser));
    }

    @Test
    void createProduct_withoutLogin_returns401() throws Exception {
        mockMvc.perform(post("/api/products")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(BODY))
                .andExpect(status().isUnauthorized());
    }

    @Test
    @WithMockUser
    void createProduct_categoryDoesNotExist_returns404() throws Exception {
        when(currentUserService.getCurrentUser()).thenReturn(currentUser);
        when(categoryService.getCategoryById(99L)).thenThrow(new CategoryNotFoundException(99L));

        mockMvc.perform(post("/api/products")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Notebook\",\"price\":100.0,\"type\":\"PHYSICAL\",\"categoryId\":99}"))
                .andExpect(status().isNotFound());
    }

    @Test
    @WithMockUser
    void updateProduct_byOwner_returnsOk() throws Exception {
        when(currentUserService.getCurrentUser()).thenReturn(currentUser);
        when(categoryService.getCategoryById(1L)).thenReturn(new Category(1L, "Tecnología", null));
        when(productService.updateProduct(eq(1L), any(Product.class), eq(currentUser))).thenReturn(buildProduct());

        mockMvc.perform(put("/api/products/1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(BODY))
                .andExpect(status().isOk());
    }

    @Test
    @WithMockUser
    void updateProduct_byAnotherUser_returns403() throws Exception {
        when(currentUserService.getCurrentUser()).thenReturn(currentUser);
        when(categoryService.getCategoryById(1L)).thenReturn(new Category(1L, "Tecnología", null));
        when(productService.updateProduct(eq(1L), any(Product.class), eq(currentUser)))
                .thenThrow(new ProductAccessDeniedException(1L));

        mockMvc.perform(put("/api/products/1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(BODY))
                .andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser
    void updateProduct_categoryDoesNotExist_returns404() throws Exception {
        when(currentUserService.getCurrentUser()).thenReturn(currentUser);
        when(categoryService.getCategoryById(99L)).thenThrow(new CategoryNotFoundException(99L));

        mockMvc.perform(put("/api/products/1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Notebook\",\"price\":100.0,\"type\":\"PHYSICAL\",\"categoryId\":99}"))
                .andExpect(status().isNotFound());
    }

    @Test
    @WithMockUser
    void updateProduct_productNotFound_returns404() throws Exception {
        when(currentUserService.getCurrentUser()).thenReturn(currentUser);
        when(categoryService.getCategoryById(1L)).thenReturn(new Category(1L, "Tecnología", null));
        when(productService.updateProduct(eq(99L), any(Product.class), eq(currentUser)))
                .thenThrow(new ProductNotFoundException(99L));

        mockMvc.perform(put("/api/products/99")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(BODY))
                .andExpect(status().isNotFound());
    }

    @Test
    @WithMockUser
    void deleteProduct_byOwner_returnsNoContent() throws Exception {
        when(currentUserService.getCurrentUser()).thenReturn(currentUser);
        when(productService.deleteProduct(1L, currentUser)).thenReturn(true);

        mockMvc.perform(delete("/api/products/1"))
                .andExpect(status().isNoContent());
    }

    @Test
    @WithMockUser
    void deleteProduct_alreadyBought_returns409() throws Exception {
        when(currentUserService.getCurrentUser()).thenReturn(currentUser);
        when(productService.deleteProduct(1L, currentUser)).thenThrow(new ProductHasOrdersException(1L));

        mockMvc.perform(delete("/api/products/1"))
                .andExpect(status().isConflict());
    }

    @Test
    @WithMockUser
    void deleteProduct_notFound_returns404() throws Exception {
        when(currentUserService.getCurrentUser()).thenReturn(currentUser);
        when(productService.deleteProduct(99L, currentUser)).thenThrow(new ProductNotFoundException(99L));

        mockMvc.perform(delete("/api/products/99"))
                .andExpect(status().isNotFound());
    }
}
