package me.pokemon;

import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Material;
import org.bukkit.entity.Allay;
import org.bukkit.entity.Frog;
import org.bukkit.entity.Mob;
import org.bukkit.entity.Rabbit;

enum Especie {
    GARDEVOIR("Gardevoir", Allay.class, Material.ALLAY_SPAWN_EGG, Material.AMETHYST_SHARD,
            "Psíquico", NamedTextColor.LIGHT_PURPLE, 1.2),
    CINDERACE("Cinderace", Rabbit.class, Material.RABBIT_SPAWN_EGG, Material.FIRE_CHARGE,
            "Bola de Fogo", NamedTextColor.GOLD, 0),
    GRENINJA("Greninja", Frog.class, Material.FROG_SPAWN_EGG, Material.PRISMARINE_SHARD,
            "Shuriken de Água", NamedTextColor.AQUA, 0);

    final String nome;
    final Class<? extends Mob> mob;
    final Material ovo;
    final Material item;
    final String habilidade;
    final NamedTextColor cor;
    final double altura; // acima dos pes do dono

    Especie(String nome, Class<? extends Mob> mob, Material ovo, Material item,
            String habilidade, NamedTextColor cor, double altura) {
        this.nome = nome;
        this.mob = mob;
        this.ovo = ovo;
        this.item = item;
        this.habilidade = habilidade;
        this.cor = cor;
        this.altura = altura;
    }
}
