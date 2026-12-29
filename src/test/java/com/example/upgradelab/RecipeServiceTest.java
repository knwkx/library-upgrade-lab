package com.example.upgradelab;

import org.junit.jupiter.api.Test;
import static org.assertj.core.api.Assertions.assertThat;

class RecipeServiceTest {
    private final RecipeService service = new RecipeService();

    @Test void loadsTypedRecipeFromYaml() throws Exception {
        Recipe recipe = service.recipe();
        assertThat(recipe.getName()).isEqualTo("Lemon rice");
        assertThat(recipe.getServings()).isEqualTo(4);
    }

    @Test void substitutesRecipeFields() throws Exception {
        assertThat(service.greeting(service.recipe()))
                .isEqualTo("Today: Lemon rice for 4 people.");
    }

    @Test void readsXmlWithDeclaredEncoding() throws Exception {
        assertThat(service.recipeXml()).contains("<name>Lemon rice</name>", "<servings>4</servings>");
    }
}
