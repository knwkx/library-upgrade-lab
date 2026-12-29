package com.example.upgradelab;

import java.io.IOException;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api")
public class RecipeController {
    private final RecipeService service;

    public RecipeController(RecipeService service) { this.service = service; }

    @GetMapping("/recipe")
    public RecipeView recipe() throws IOException {
        Recipe recipe = service.recipe();
        return new RecipeView(recipe.getName(), recipe.getServings(), service.greeting(recipe));
    }

    @GetMapping(value = "/recipe.xml", produces = MediaType.APPLICATION_XML_VALUE)
    public String xml() throws IOException { return service.recipeXml(); }

    public record RecipeView(String name, int servings, String greeting) { }
}
