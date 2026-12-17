package me.pokemon;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextColor;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.Plugin;

import java.util.List;

final class Itens {

    static final String RELIQUIA = "reliquia";

    private final NamespacedKey chave;

    Itens(Plugin plugin) {
        this.chave = new NamespacedKey(plugin, "tipo");
    }

    ItemStack reliquia() {
        return criar(Material.HEART_OF_THE_SEA, "Relíquia Pokémon", NamedTextColor.RED,
                "Botão direito: escolher ou guardar o Pokémon", RELIQUIA);
    }

    ItemStack ovo(Especie e) {
        return criar(e.ovo, e.nome, e.cor, "Habilidade: " + e.habilidade, "ovo_" + e.name());
    }

    ItemStack habilidade(Especie e) {
        return criar(e.item, e.habilidade, e.cor,
                "Mire no inimigo e clique com o botão direito", e.name());
    }

    private ItemStack criar(Material material, String nome, TextColor cor, String descricao, String tipo) {
        ItemStack item = new ItemStack(material);
        ItemMeta meta = item.getItemMeta();
        meta.displayName(Component.text(nome, cor).decoration(TextDecoration.ITALIC, false));
        meta.lore(List.of(Component.text(descricao, NamedTextColor.GRAY)
                .decoration(TextDecoration.ITALIC, false)));
        meta.setEnchantmentGlintOverride(true);
        meta.getPersistentDataContainer().set(chave, PersistentDataType.STRING, tipo);
        item.setItemMeta(meta);
        return item;
    }

    /** Tipo do item do plugin, ou null se for um item comum. */
    String tipo(ItemStack item) {
        if (item == null || !item.hasItemMeta()) return null;
        return item.getItemMeta().getPersistentDataContainer().get(chave, PersistentDataType.STRING);
    }

    boolean ehHabilidade(ItemStack item) {
        String tipo = tipo(item);
        if (tipo == null) return false;
        for (Especie e : Especie.values()) {
            if (e.name().equals(tipo)) return true;
        }
        return false;
    }
}
