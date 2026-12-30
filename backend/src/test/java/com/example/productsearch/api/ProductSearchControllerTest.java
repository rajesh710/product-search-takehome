package com.example.productsearch.api;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.example.productsearch.search.Category;
import com.example.productsearch.search.ProductSearchService;
import com.example.productsearch.search.SearchRequest;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(ProductSearchController.class)
class ProductSearchControllerTest {

    @Autowired
    MockMvc mvc;

    @MockitoBean
    ProductSearchService service;

    @Test
    void returnsSearchResultInTheDocumentedShape() throws Exception {
        when(service.search(any())).thenReturn(new ProductSearchResponse(
                List.of(new ProductDto("FIX-001", "Alpha Drill", Category.TOOLS, 10_000),
                        new ProductDto("FIX-002", "Alpha Drill", Category.TOOLS, 12_000)),
                0, 2, 3, 2));

        mvc.perform(get("/api/products/search")
                        .param("q", " ALPHA ").param("category", "TOOLS")
                        .param("page", "0").param("size", "2"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items.length()").value(2))
                .andExpect(jsonPath("$.items[0].id").value("FIX-001"))
                .andExpect(jsonPath("$.items[0].name").value("Alpha Drill"))
                .andExpect(jsonPath("$.items[0].category").value("TOOLS"))
                .andExpect(jsonPath("$.items[0].priceCents").value(10_000))
                .andExpect(jsonPath("$.page").value(0))
                .andExpect(jsonPath("$.size").value(2))
                .andExpect(jsonPath("$.total").value(3))
                .andExpect(jsonPath("$.totalPages").value(2))
                // internal fields must never leak
                .andExpect(jsonPath("$.items[0].nameKey").doesNotExist())
                .andExpect(jsonPath("$.items[0].active").doesNotExist());
    }

    @Test
    void passesNormalisedParametersToTheService() throws Exception {
        when(service.search(any())).thenReturn(new ProductSearchResponse(List.of(), 1, 5, 0, 0));

        mvc.perform(get("/api/products/search")
                        .param("q", "  A+B ").param("category", "ELECTRONICS")
                        .param("page", "1").param("size", "5"))
                .andExpect(status().isOk());

        ArgumentCaptor<SearchRequest> captor = ArgumentCaptor.forClass(SearchRequest.class);
        verify(service).search(captor.capture());
        assertThat(captor.getValue()).isEqualTo(new SearchRequest("a+b", Category.ELECTRONICS, 1, 5));
    }

    @Test
    void usesDefaultsWhenNoParametersAreGiven() throws Exception {
        when(service.search(any())).thenReturn(new ProductSearchResponse(List.of(), 0, 20, 0, 0));

        mvc.perform(get("/api/products/search")).andExpect(status().isOk());

        ArgumentCaptor<SearchRequest> captor = ArgumentCaptor.forClass(SearchRequest.class);
        verify(service).search(captor.capture());
        assertThat(captor.getValue()).isEqualTo(new SearchRequest("", null, 0, 20));
    }

    @ParameterizedTest
    @CsvSource({
            "page,-1", "page,1001", "page,abc",
            "size,0", "size,101", "size,abc",
            "category,TO", "category,tools"
    })
    void invalidParametersAreRejectedWith400AndNeverReachTheService(String name, String value) throws Exception {
        mvc.perform(get("/api/products/search").param(name, value))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").isNotEmpty());

        verify(service, never()).search(any());
    }

    @Test
    void overlongQueryIsRejectedWith400() throws Exception {
        mvc.perform(get("/api/products/search").param("q", "x".repeat(81)))
                .andExpect(status().isBadRequest());

        verify(service, never()).search(any());
    }
}
