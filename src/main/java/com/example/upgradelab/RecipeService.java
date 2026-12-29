package com.example.upgradelab;

import java.io.IOException;
import java.io.InputStream;
import java.util.Map;
import java.util.Objects;
import org.apache.commons.io.IOUtils;
import org.apache.commons.io.input.XmlStreamReader;
import org.apache.commons.text.StringSubstitutor;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Service;
import org.yaml.snakeyaml.Yaml;
import org.yaml.snakeyaml.constructor.Constructor;

@Service
public class RecipeService {
    public Recipe recipe() throws IOException {
        // Deprecated in 1.33; removed in 2.x. The upgrade must adapt this call.
        Yaml yaml = new Yaml(new Constructor(Recipe.class));
        try (InputStream input = new ClassPathResource("demo/recipe.yaml").getInputStream()) {
            return Objects.requireNonNull(yaml.load(input), "Recipe is missing");
        }
    }

    public String greeting(Recipe recipe) {
        // A fixed application template and explicit lookup map; no dynamic lookups.
        return new StringSubstitutor(Map.of("name", recipe.getName(),
                "servings", recipe.getServings()))
                .replace("Today: ${name} for ${servings} people.");
    }

    public String recipeXml() throws IOException {
        // Only a bundled fixture is read; exercises the API named in the IO CVE.
        try (InputStream input = new ClassPathResource("demo/recipe.xml").getInputStream();
             XmlStreamReader reader = new XmlStreamReader(input)) {
            return IOUtils.toString(reader);
        }
    }
}
