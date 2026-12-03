package com.cosmocats.marketplace.web.category;

import static org.hamcrest.Matchers.endsWith;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.cosmocats.marketplace.application.category.CategoryService;
import com.cosmocats.marketplace.application.exception.CategoryAlreadyExistsException;
import com.cosmocats.marketplace.application.exception.CategoryInUseException;
import com.cosmocats.marketplace.application.exception.CategoryNotFoundException;
import com.cosmocats.marketplace.domain.category.Category;
import java.util.List;
import com.cosmocats.marketplace.support.WebSecurityTestConfig;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(CategoryController.class)
@Import({CategoryMapperImpl.class, WebSecurityTestConfig.class})
@WithMockUser(roles = "ADMIN")
class CategoryControllerTest {

    private static final String CATEGORIES = "/api/v1/categories";
    private static final Category TOYS = Category.builder().id(1L).name("Toys").build();

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private CategoryService categoryService;

    @Test
    void listAndGet() throws Exception {
        when(categoryService.getCategories()).thenReturn(List.of(TOYS));
        when(categoryService.getCategory(1L)).thenReturn(TOYS);

        mockMvc.perform(get(CATEGORIES)).andExpect(status().isOk()).andExpect(jsonPath("$[0].name").value("Toys"));
        mockMvc.perform(get(CATEGORIES + "/1")).andExpect(status().isOk()).andExpect(jsonPath("$.id").value(1));
    }

    @Test
    void createReturns201WithLocation() throws Exception {
        when(categoryService.createCategory("Drinks")).thenReturn(Category.builder().id(7L).name("Drinks").build());

        mockMvc.perform(post(CATEGORIES).contentType(MediaType.APPLICATION_JSON).content("{\"name\":\"Drinks\"}"))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", endsWith(CATEGORIES + "/7")));
    }

    @ParameterizedTest
    @ValueSource(strings = {"{}", "{\"name\":\" \"}", "{\"name\":\"xxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxx\"}"})
    void invalidNameIs400(String body) throws Exception {
        mockMvc.perform(post(CATEGORIES).contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors[0].field").value("name"));
        verifyNoInteractions(categoryService);
    }

    @Test
    void renameAndErrors() throws Exception {
        when(categoryService.renameCategory(1L, "Kitty toys")).thenReturn(TOYS.toBuilder().name("Kitty toys").build());
        when(categoryService.renameCategory(1L, "Food")).thenThrow(new CategoryAlreadyExistsException("Food"));
        when(categoryService.getCategory(9L)).thenThrow(new CategoryNotFoundException(9L));

        mockMvc.perform(put(CATEGORIES + "/1").contentType(MediaType.APPLICATION_JSON).content("{\"name\":\"Kitty toys\"}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.name").value("Kitty toys"));
        mockMvc.perform(put(CATEGORIES + "/1").contentType(MediaType.APPLICATION_JSON).content("{\"name\":\"Food\"}"))
                .andExpect(status().isConflict()).andExpect(jsonPath("$.type").value("https://cosmo-cats.market/errors/category-already-exists"));
        mockMvc.perform(get(CATEGORIES + "/9")).andExpect(status().isUnprocessableContent());
    }

    @Test
    void deleteAndConflicts() throws Exception {
        doThrow(new CategoryInUseException(1L)).when(categoryService).deleteCategory(1L);
        doThrow(new DataIntegrityViolationException("fk")).when(categoryService).deleteCategory(2L);

        mockMvc.perform(delete(CATEGORIES + "/3")).andExpect(status().isNoContent());
        mockMvc.perform(delete(CATEGORIES + "/1"))
                .andExpect(status().isConflict()).andExpect(jsonPath("$.type").value("https://cosmo-cats.market/errors/category-in-use"));
        mockMvc.perform(delete(CATEGORIES + "/2"))
                .andExpect(status().isConflict()).andExpect(jsonPath("$.type").value("https://cosmo-cats.market/errors/conflict"));
    }
}
