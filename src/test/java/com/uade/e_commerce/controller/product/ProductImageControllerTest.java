package com.uade.e_commerce.controller.product;

import static org.hamcrest.Matchers.hasSize;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.List;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import com.uade.e_commerce.dto.product.ProductImageResponseDTO;
import com.uade.e_commerce.exception.ProductAccessDeniedException;
import com.uade.e_commerce.model.Role;
import com.uade.e_commerce.model.User;
import com.uade.e_commerce.security.CurrentUserService;
import com.uade.e_commerce.security.JwtService;
import com.uade.e_commerce.service.ProductImageService;
import org.springframework.context.annotation.Import;
import com.uade.e_commerce.security.SecurityConfig;

import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;

import org.junit.jupiter.api.BeforeEach;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

@WebMvcTest(ProductImageController.class)
@Import(SecurityConfig.class)
class ProductImageControllerTest {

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
    private ProductImageService productImageService;

    @MockitoBean
    private CurrentUserService currentUserService;

    @MockitoBean
    private JwtService jwtService;

    private final User currentUser = new User(2L, "Ada", "Lovelace", "ada@test.com", "hash", "L1", null, true, Role.USER);

    @MockitoBean
    private UserDetailsService userDetailsService;

    private ProductImageResponseDTO buildResponse() {
        ProductImageResponseDTO dto = new ProductImageResponseDTO();
        dto.setId(1L);
        dto.setUrl("http://img/1.png");
        dto.setImageOrder(1);
        dto.setProductId(1L);
        return dto;
    }

    @Test
    void getImagesByProductId_returnsList() throws Exception {
        when(productImageService.getImagesByProductId(1L)).thenReturn(List.of(buildResponse()));

        mockMvc.perform(get("/api/products/1/images"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].url").value("http://img/1.png"));
    }

    @Test
    @WithMockUser
    void addImageToProduct_byOwner_returnsCreated() throws Exception {
        when(currentUserService.getCurrentUser()).thenReturn(currentUser);
        when(productImageService.addImageToProduct(eq(1L), any(), eq(currentUser))).thenReturn(buildResponse());

        mockMvc.perform(post("/api/products/1/images")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"url\":\"http://img/1.png\",\"imageOrder\":1}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(1));
    }

    @Test
    @WithMockUser
    void uploadImages_byOwner_returnsCreatedWithTheSavedImages() throws Exception {
        when(currentUserService.getCurrentUser()).thenReturn(currentUser);
        when(productImageService.uploadImages(eq(1L), any(), eq(currentUser))).thenReturn(List.of(buildResponse()));

        MockMultipartFile photo = new MockMultipartFile(
            "files", "foto.png", "image/png", new byte[] { 1, 2, 3 });

        mockMvc.perform(multipart("/api/products/1/images/upload").file(photo))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].url").value("http://img/1.png"));
    }

    @Test
    @WithMockUser
    void uploadImages_byAnotherUser_returns403() throws Exception {
        when(currentUserService.getCurrentUser()).thenReturn(currentUser);
        when(productImageService.uploadImages(eq(1L), any(), eq(currentUser)))
                .thenThrow(new ProductAccessDeniedException(1L));

        MockMultipartFile photo = new MockMultipartFile(
            "files", "foto.png", "image/png", new byte[] { 1, 2, 3 });

        mockMvc.perform(multipart("/api/products/1/images/upload").file(photo))
                .andExpect(status().isForbidden());
    }

    @Test
    void uploadImages_withoutLogin_returns401() throws Exception {
        MockMultipartFile photo = new MockMultipartFile(
            "files", "foto.png", "image/png", new byte[] { 1, 2, 3 });

        mockMvc.perform(multipart("/api/products/1/images/upload").file(photo))
                .andExpect(status().isUnauthorized());
    }

    @Test
    @WithMockUser
    void deleteProductImage_byOwner_returnsNoContent() throws Exception {
        when(currentUserService.getCurrentUser()).thenReturn(currentUser);

        mockMvc.perform(delete("/api/products/1/images/1"))
                .andExpect(status().isNoContent());

        verify(productImageService).deleteProductImage(1L, 1L, currentUser);
    }
}
