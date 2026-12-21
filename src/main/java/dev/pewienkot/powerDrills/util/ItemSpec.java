package dev.pewienkot.powerDrills.util;

import com.destroystokyo.paper.profile.PlayerProfile;
import com.destroystokyo.paper.profile.ProfileProperty;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.inventory.meta.SkullMeta;
import org.jetbrains.annotations.Nullable;

import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.UUID;
import java.util.regex.Pattern;

/**
 * Describes how an item looks - the one place which understands what can be written in a <code>material</code>
 * option of the config:
 * <ul>
 *     <li>a normal material, ex. <code>DIAMOND_PICKAXE</code></li>
 *     <li>a <b>head texture</b> in Base64 [the "Value" of a head from minecraft-heads.com],
 *     optionally with the prefix <code>head:</code></li>
 *     <li>a link to a skin texture, ex. <code>http://textures.minecraft.net/texture/...</code></li>
 * </ul>
 * and, only for items the plugin creates, the optional <code>custom-model-data</code> and <code>model</code> options.
 *
 * @param material        Material of the item, <code>PLAYER_HEAD</code> for heads
 * @param texture         Base64 texture of the head, <code>null</code> if it is not a head with a texture
 * @param customModelData Custom model data number, <code>null</code> if none
 * @param model           Item model key [<code>namespace:key</code>], <code>null</code> if none
 */
public record ItemSpec(
        Material material,
        @Nullable String texture,
        @Nullable Integer customModelData,
        @Nullable NamespacedKey model
) {

    private static final Pattern BASE64 = Pattern.compile("[A-Za-z0-9+/_-]{20,}={0,2}");

    // ====================================== PARSING

    /** @return Spec of a plain material **/
    public static ItemSpec of(Material material) {
        return new ItemSpec(material, null, null, null);
    }

    /**
     * @param raw A material name, a Base64 head texture or a texture link
     * @return The spec, or <code>null</code> if the text is none of these
     */
    public static @Nullable ItemSpec parse(@Nullable String raw) {
        if (raw == null || raw.isBlank()) return null;
        String text = raw.trim();

        Material material = Material.matchMaterial(text);
        if (material != null) {
            return material.isAir() || !material.isItem() ? null : of(material);
        }

        // --------- HEAD
        if (text.regionMatches(true, 0, "head:", 0, 5)) text = text.substring(5).trim();
        if (text.startsWith("http://") || text.startsWith("https://")) text = encodeLink(text);

        return isTexture(text) ? new ItemSpec(Material.PLAYER_HEAD, text, null, null) : null;
    }

    /**
     * Reads the item from a section of the config
     * @param section The section of the item
     * @param key     Key with the material / head, usually <code>material</code>
     * @param def     Value used when the key is missing
     * @return The spec, or <code>null</code> if the value is invalid
     */
    public static @Nullable ItemSpec fromSection(ConfigurationSection section, String key, String def) {
        ItemSpec spec = parse(section.getString(key, def));
        if (spec == null) return null;

        Integer customModelData = section.contains("custom-model-data") ? section.getInt("custom-model-data") : null;
        NamespacedKey model = section.contains("model") ? NamespacedKey.fromString(section.getString("model", "")) : null;

        return new ItemSpec(spec.material, spec.texture, customModelData, model);
    }

    private static boolean isTexture(String text) {
        if (!BASE64.matcher(text).matches()) return false;

        try {
            String json = new String(Base64.getDecoder().decode(text), StandardCharsets.UTF_8);
            return json.contains("textures");
        } catch (IllegalArgumentException e) {
            return false;
        }
    }

    private static String encodeLink(String link) {
        String json = "{\"textures\":{\"SKIN\":{\"url\":\"" + link + "\"}}}";
        return Base64.getEncoder().encodeToString(json.getBytes(StandardCharsets.UTF_8));
    }

    // ====================================== CREATING

    /** @return <code>true</code>, if this is a head with a texture **/
    public boolean isHead() {
        return texture != null;
    }

    /** @return A new item looking like the spec **/
    public ItemStack create(int amount) {
        ItemStack item = new ItemStack(material, Math.max(1, amount));

        if (texture != null) {
            item.editMeta(SkullMeta.class, meta -> {
                PlayerProfile profile = Bukkit.createProfile(UUID.nameUUIDFromBytes(texture.getBytes(StandardCharsets.UTF_8)), null);
                profile.setProperty(new ProfileProperty("textures", texture));
                meta.setPlayerProfile(profile);
            });
        }

        if (customModelData != null || model != null) {
            item.editMeta(meta -> applyModel(meta));
        }

        return item;
    }

    /** Sets the custom model data and the model on a meta which is being edited **/
    public void applyModel(ItemMeta meta) {
        if (customModelData != null) meta.setCustomModelData(customModelData);
        if (model != null) meta.setItemModel(model);
    }

    // ====================================== READING

    /** @return The Base64 texture of a head item, <code>null</code> if the item is not a head with a texture **/
    public static @Nullable String textureOf(ItemStack item) {
        if (!(item.getItemMeta() instanceof SkullMeta skull) || skull.getPlayerProfile() == null) return null;

        for (ProfileProperty property : skull.getPlayerProfile().getProperties()) {
            if (property.getName().equals("textures")) return property.getValue();
        }
        return null;
    }

}
