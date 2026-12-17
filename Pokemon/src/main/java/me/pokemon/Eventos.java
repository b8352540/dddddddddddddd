package me.pokemon;

import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.entity.EntityPortalEvent;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.event.inventory.PrepareItemCraftEvent;
import org.bukkit.event.player.PlayerDropItemEvent;
import org.bukkit.event.player.PlayerInteractEntityEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;
import org.bukkit.plugin.Plugin;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

final class Eventos implements Listener {

    private final Plugin plugin;
    private final Itens itens;
    private final Companheiros companheiros;
    private final Menus menus;
    private final Habilidades habilidades;
    private final Map<UUID, Integer> ultimoClique = new HashMap<>();

    Eventos(Plugin plugin, Itens itens, Companheiros companheiros, Menus menus, Habilidades habilidades) {
        this.plugin = plugin;
        this.itens = itens;
        this.companheiros = companheiros;
        this.menus = menus;
        this.habilidades = habilidades;
    }

    @EventHandler
    public void aoClicar(PlayerInteractEvent event) {
        Action acao = event.getAction();
        if (acao != Action.RIGHT_CLICK_AIR && acao != Action.RIGHT_CLICK_BLOCK) return;
        if (itens.tipo(event.getItem()) == null) return;
        event.setCancelled(true);
        usar(event.getPlayer(), event.getItem());
    }

    @EventHandler
    public void aoClicarEntidade(PlayerInteractEntityEvent event) {
        ItemStack item = event.getPlayer().getInventory().getItem(event.getHand());
        if (companheiros.ehCompanheiro(event.getRightClicked())) event.setCancelled(true);
        if (itens.tipo(item) == null) return;
        event.setCancelled(true);
        if (event.getHand() == EquipmentSlot.HAND) usar(event.getPlayer(), item);
    }

    private void usar(Player player, ItemStack item) {
        // um clique pode gerar dois eventos
        int agora = plugin.getServer().getCurrentTick();
        Integer antes = ultimoClique.put(player.getUniqueId(), agora);
        if (antes != null && agora - antes < 4) return;

        String tipo = itens.tipo(item);
        Companheiros.Ativo ativo = companheiros.de(player);
        if (Itens.RELIQUIA.equals(tipo)) {
            if (ativo != null) {
                companheiros.guardar(player);
                Companheiros.aviso(player, ativo.especie.nome + ", volte!", NamedTextColor.YELLOW);
                return;
            }
            long falta = companheiros.falta(player, "pokebola");
            if (falta > 0) {
                Companheiros.aviso(player, "Pokébola recarregando: " + falta + "s", NamedTextColor.RED);
                return;
            }
            menus.abrirEscolha(player);
        } else if (ativo != null && ativo.especie.name().equals(tipo)) {
            habilidades.usar(player, ativo);
        } else {
            companheiros.limparItens(player); // item de um pokemon que ja saiu
        }
    }

    @EventHandler(ignoreCancelled = true)
    public void aoDropar(PlayerDropItemEvent event) {
        if (itens.ehHabilidade(event.getItemDrop().getItemStack())) event.setCancelled(true);
    }

    @EventHandler
    public void aoMorrer(PlayerDeathEvent event) {
        event.getDrops().removeIf(itens::ehHabilidade);
        companheiros.guardar(event.getEntity());
    }

    @EventHandler
    public void aoEntrar(PlayerJoinEvent event) {
        companheiros.limparItens(event.getPlayer());
    }

    @EventHandler
    public void aoSair(PlayerQuitEvent event) {
        companheiros.guardar(event.getPlayer());
        ultimoClique.remove(event.getPlayer().getUniqueId());
    }

    @EventHandler(ignoreCancelled = true)
    public void aoSofrerDano(EntityDamageEvent event) {
        if (companheiros.ehCompanheiro(event.getEntity())) event.setCancelled(true);
    }

    @EventHandler(ignoreCancelled = true)
    public void aoEntrarNoPortal(EntityPortalEvent event) {
        if (companheiros.ehCompanheiro(event.getEntity())) event.setCancelled(true);
    }

    @EventHandler
    public void aoCraftar(PrepareItemCraftEvent event) {
        for (ItemStack item : event.getInventory().getMatrix()) {
            if (itens.tipo(item) != null) {
                event.getInventory().setResult(null);
                return;
            }
        }
    }
}
