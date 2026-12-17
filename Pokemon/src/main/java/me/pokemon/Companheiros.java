package me.pokemon;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Location;
import org.bukkit.NamespacedKey;
import org.bukkit.Sound;
import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeInstance;
import org.bukkit.attribute.AttributeModifier;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Mob;
import org.bukkit.entity.Player;
import org.bukkit.entity.Rabbit;
import org.bukkit.inventory.EquipmentSlotGroup;
import org.bukkit.inventory.ItemStack;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.Plugin;
import org.bukkit.util.Vector;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/** Controla qual Pokemon cada jogador esta usando. */
final class Companheiros {

    static final class Ativo {
        final Especie especie;
        final long fim;
        Mob mob;

        Ativo(Especie especie, long fim) {
            this.especie = especie;
            this.fim = fim;
        }
    }

    private final Plugin plugin;
    private final Itens itens;
    private final AttributeModifier vidaExtra;
    private final Map<UUID, Ativo> ativos = new HashMap<>();

    Companheiros(Plugin plugin, Itens itens) {
        this.plugin = plugin;
        this.itens = itens;
        this.vidaExtra = new AttributeModifier(new NamespacedKey(plugin, "vida_extra"),
                plugin.getConfig().getDouble("vida-extra"),
                AttributeModifier.Operation.ADD_NUMBER, EquipmentSlotGroup.ANY);
    }

    Ativo de(Player player) {
        return ativos.get(player.getUniqueId());
    }

    boolean ehCompanheiro(Entity entidade) {
        return ativos.values().stream().anyMatch(a -> a.mob.getUniqueId().equals(entidade.getUniqueId()));
    }

    /** Retorna quantos segundos faltam para a recarga, ou 0 se estiver livre. */
    long falta(Player player, String nome) {
        long fim = player.getPersistentDataContainer()
                .getOrDefault(new NamespacedKey(plugin, nome), PersistentDataType.LONG, 0L);
        return Math.max(0, (fim - System.currentTimeMillis() + 999) / 1000);
    }

    void iniciarRecarga(Player player, String nome, int segundos) {
        player.getPersistentDataContainer().set(new NamespacedKey(plugin, nome),
                PersistentDataType.LONG, System.currentTimeMillis() + segundos * 1000L);
    }

    void invocar(Player player, Especie especie) {
        if (ativos.containsKey(player.getUniqueId()) || falta(player, "pokebola") > 0) return;
        if (player.getInventory().firstEmpty() == -1) {
            aviso(player, "Libere um espaço no inventário.", NamedTextColor.RED);
            return;
        }
        Ativo ativo = new Ativo(especie,
                System.currentTimeMillis() + plugin.getConfig().getInt("duracao-segundos") * 1000L);
        ativo.mob = criarMob(player, especie);
        ativos.put(player.getUniqueId(), ativo);

        player.getInventory().addItem(itens.habilidade(especie));
        AttributeInstance vida = player.getAttribute(Attribute.MAX_HEALTH);
        vida.removeModifier(vidaExtra);
        vida.addTransientModifier(vidaExtra);
        player.setHealth(Math.min(vida.getValue(), player.getHealth() + vidaExtra.getAmount()));

        player.playSound(player.getLocation(), Sound.ENTITY_PLAYER_LEVELUP, 1f, 1.4f);
        aviso(player, especie.nome + ", eu escolho você!", especie.cor);
    }

    private Mob criarMob(Player dono, Especie especie) {
        return dono.getWorld().spawn(posicao(dono, especie), especie.mob, mob -> {
            mob.customName(Component.text(especie.nome + " de " + dono.getName(), especie.cor));
            mob.setCustomNameVisible(true);
            mob.setAI(false); // o movimento e feito pelo plugin
            mob.setInvulnerable(true);
            mob.setCollidable(false);
            mob.setPersistent(false);
            mob.setRemoveWhenFarAway(false);
            mob.setCanPickupItems(false);
            if (mob instanceof Rabbit coelho) coelho.setRabbitType(Rabbit.Type.WHITE);
        });
    }

    /** Lugar ao lado e um pouco atras do dono. */
    private Location posicao(Player dono, Especie especie) {
        Location base = dono.getLocation();
        double yaw = Math.toRadians(base.getYaw());
        Vector frente = new Vector(-Math.sin(yaw), 0, Math.cos(yaw));
        Vector lado = new Vector(-frente.getZ(), 0, frente.getX());
        Location alvo = base.clone().add(lado.multiply(1.4)).subtract(frente.multiply(0.8));
        if (!alvo.getBlock().isPassable()) alvo = base.clone();
        alvo.add(0, especie.altura, 0);
        alvo.setPitch(0);
        return alvo;
    }

    void tick() {
        long agora = System.currentTimeMillis();
        double longe = plugin.getConfig().getDouble("distancia-teleporte");
        for (UUID id : new ArrayList<>(ativos.keySet())) {
            Player dono = plugin.getServer().getPlayer(id);
            Ativo ativo = ativos.get(id);
            if (dono == null) continue;
            if (agora >= ativo.fim) {
                guardar(dono);
                aviso(dono, "O tempo do seu Pokémon acabou.", NamedTextColor.YELLOW);
                continue;
            }
            if (dono.isDead()) continue;
            Location alvo = posicao(dono, ativo.especie);
            if (!ativo.mob.isValid()) {
                ativo.mob.remove();
                ativo.mob = criarMob(dono, ativo.especie);
                continue;
            }
            Location atual = ativo.mob.getLocation();
            if (!atual.getWorld().equals(alvo.getWorld()) || atual.distance(alvo) > longe) {
                ativo.mob.teleport(alvo);
                continue;
            }
            Vector passo = alvo.toVector().subtract(atual.toVector());
            double distancia = passo.length();
            if (distancia < 0.3) continue;
            passo.normalize().multiply(Math.min(0.35, distancia));
            Location proximo = atual.clone().add(passo);
            proximo.setDirection(passo.clone().setY(0));
            proximo.setPitch(0);
            ativo.mob.teleport(proximo);
        }
    }

    /** Desequipa o Pokemon e inicia a recarga da pokebola. */
    void guardar(Player player) {
        Ativo ativo = ativos.remove(player.getUniqueId());
        if (ativo == null) return;
        ativo.mob.remove();
        limparItens(player);
        AttributeInstance vida = player.getAttribute(Attribute.MAX_HEALTH);
        vida.removeModifier(vidaExtra);
        if (player.getHealth() > vida.getValue()) player.setHealth(vida.getValue());
        iniciarRecarga(player, "pokebola", plugin.getConfig().getInt("recarga-pokebola-segundos"));
    }

    void limparItens(Player player) {
        ItemStack[] conteudo = player.getInventory().getContents();
        for (int i = 0; i < conteudo.length; i++) {
            if (itens.ehHabilidade(conteudo[i])) player.getInventory().setItem(i, null);
        }
        if (itens.ehHabilidade(player.getItemOnCursor())) player.setItemOnCursor(null);
    }

    void guardarTodos() {
        for (UUID id : new ArrayList<>(ativos.keySet())) {
            Player player = plugin.getServer().getPlayer(id);
            if (player != null) guardar(player);
        }
    }

    static void aviso(Player player, String texto, NamedTextColor cor) {
        player.sendActionBar(Component.text(texto, cor));
    }
}
