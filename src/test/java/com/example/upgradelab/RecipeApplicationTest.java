package com.example.upgradelab;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.web.servlet.MockMvc;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
class RecipeApplicationTest {
    @Autowired private MockMvc mvc;

    @Test void servesRecipe() throws Exception {
        mvc.perform(get("/api/recipe")).andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Lemon rice"))
                .andExpect(jsonPath("$.servings").value(4))
                .andExpect(jsonPath("$.greeting").value("Today: Lemon rice for 4 people."));
    }

    @Test void servesXml() throws Exception {
        mvc.perform(get("/api/recipe.xml")).andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith("application/xml"))
                .andExpect(xpath("/recipe/name").string("Lemon rice"));
    }

    @Test void servesHomePage() throws Exception {
        mvc.perform(get("/index.html")).andExpect(status().isOk())
                .andExpect(content().string(org.hamcrest.Matchers.containsString("Library Upgrade Lab")));
    }
}
