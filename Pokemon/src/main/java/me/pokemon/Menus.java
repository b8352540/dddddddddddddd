package me.pokemon;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Bukkit;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;

final class Menus implements CommandExecutor, Listener {

    private static final class Bau implements InventoryHolder {
        private Inventory inventario;

        @Override
        public Inventory getInventory() {
            return inventario;
        }
    }

    private final Itens itens;
    private final Companheiros companheiros;

    Menus(Itens itens, Companheiros companheiros) {
        this.itens = itens;
        this.companheiros = companheiros;
    }

    private Bau criar(String titulo) {
        Bau bau = new Bau();
        bau.inventario = Bukkit.createInventory(bau, 27, Component.text(titulo, NamedTextColor.DARK_RED));
        return bau;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!(sender instanceof Player player)) {
            sender.sendMessage("Apenas jogadores podem usar este comando.");
            return true;
        }
        Bau bau = criar("Pokémon");
        bau.inventario.setItem(13, itens.reliquia());
        player.openInventory(bau.inventario);
        return true;
    }

    void abrirEscolha(Player player) {
        Bau bau = criar("Escolha seu Pokémon");
        int posicao = 11;
        for (Especie e : Especie.values()) {
            bau.inventario.setItem(posicao, itens.ovo(e));
            posicao += 2;
        }
        player.openInventory(bau.inventario);
    }

    @EventHandler
    public void aoClicar(InventoryClickEvent event) {
        if (!(event.getView().getTopInventory().getHolder() instanceof Bau)) return;
        event.setCancelled(true);
        if (event.getClickedInventory() != event.getView().getTopInventory()) return;
        if (!(event.getWhoClicked() instanceof Player player)) return;

        String tipo = itens.tipo(event.getCurrentItem());
        if (Itens.RELIQUIA.equals(tipo)) {
            player.getInventory().addItem(itens.reliquia());
            return;
        }
        for (Especie e : Especie.values()) {
            if (("ovo_" + e.name()).equals(tipo)) {
                player.closeInventory();
                companheiros.invocar(player, e);
                return;
            }
        }
    }

    @EventHandler
    public void aoArrastar(InventoryDragEvent event) {
        if (event.getView().getTopInventory().getHolder() instanceof Bau) event.setCancelled(true);
    }
}
