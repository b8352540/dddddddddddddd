package me.pokemon;

import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.World;
import org.bukkit.entity.ArmorStand;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.plugin.Plugin;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.util.RayTraceResult;
import org.bukkit.util.Vector;

final class Habilidades {

    private final Plugin plugin;
    private final Companheiros companheiros;

    Habilidades(Plugin plugin, Companheiros companheiros) {
        this.plugin = plugin;
        this.companheiros = companheiros;
    }

    void usar(Player player, Companheiros.Ativo ativo) {
        LivingEntity alvo = mirado(player);
        if (alvo == null) return; // ninguem na mira: nada acontece e nao gasta a recarga

        long falta = companheiros.falta(player, "habilidade");
        if (falta > 0) {
            Companheiros.aviso(player, "Recarregando: " + falta + "s", NamedTextColor.RED);
            return;
        }
        companheiros.iniciarRecarga(player, "habilidade",
                plugin.getConfig().getInt("recarga-habilidade-segundos"));

        Especie especie = ativo.especie;
        Particle particula = switch (especie) {
            case GARDEVOIR -> Particle.WITCH;
            case CINDERACE -> Particle.FLAME;
            case GRENINJA -> Particle.SPLASH;
        };
        rastro(ativo.mob.getLocation().add(0, 0.5, 0), alvo.getLocation().add(0, alvo.getHeight() / 2, 0), particula);
        alvo.damage(plugin.getConfig().getDouble("dano." + especie.name().toLowerCase(java.util.Locale.ROOT)), player);

        switch (especie) {
            case GARDEVOIR -> {
                alvo.addPotionEffect(new PotionEffect(PotionEffectType.LEVITATION, 60, 1));
                player.getWorld().playSound(alvo.getLocation(), Sound.ENTITY_ILLUSIONER_CAST_SPELL, 1f, 1f);
            }
            case CINDERACE -> {
                alvo.setFireTicks(100);
                player.getWorld().playSound(alvo.getLocation(), Sound.ENTITY_BLAZE_SHOOT, 1f, 1f);
            }
            case GRENINJA -> {
                alvo.addPotionEffect(new PotionEffect(PotionEffectType.SLOWNESS, 100, 2));
                player.getWorld().playSound(alvo.getLocation(), Sound.ENTITY_PLAYER_SPLASH, 1f, 1.3f);
            }
        }
        Companheiros.aviso(player, especie.nome + " usou " + especie.habilidade + "!", especie.cor);
    }

    private LivingEntity mirado(Player player) {
        World mundo = player.getWorld();
        Location olho = player.getEyeLocation();
        double alcance = plugin.getConfig().getDouble("alcance-habilidade");
        RayTraceResult parede = mundo.rayTraceBlocks(olho, olho.getDirection(), alcance);
        if (parede != null) alcance = parede.getHitPosition().distance(olho.toVector());

        RayTraceResult acerto = mundo.rayTraceEntities(olho, olho.getDirection(), alcance, 0.3, e ->
                e instanceof LivingEntity && !(e instanceof ArmorStand) && !e.equals(player)
                        && !companheiros.ehCompanheiro(e)
                        && !(e instanceof Player p && (!mundo.getPVP()
                        || p.getGameMode() == GameMode.CREATIVE || p.getGameMode() == GameMode.SPECTATOR)));
        return acerto == null ? null : (LivingEntity) acerto.getHitEntity();
    }

    private void rastro(Location de, Location ate, Particle particula) {
        Vector caminho = ate.toVector().subtract(de.toVector());
        int pontos = (int) (caminho.length() * 3);
        for (int i = 0; i <= pontos; i++) {
            Location ponto = de.clone().add(caminho.clone().multiply((double) i / Math.max(1, pontos)));
            de.getWorld().spawnParticle(particula, ponto, 3, 0.05, 0.05, 0.05, 0);
        }
    }
}
