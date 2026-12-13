package nexa.solution.model;

import org.bukkit.Material;

import java.util.List;

public record StateVisual(
        Material material,
        int amount,
        boolean glow,
        String name,
        List<String> lore
) {
}
