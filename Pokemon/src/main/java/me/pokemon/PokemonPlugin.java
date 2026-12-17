package me.pokemon;

import org.bukkit.plugin.java.JavaPlugin;

public final class PokemonPlugin extends JavaPlugin {

    private Companheiros companheiros;

    @Override
    public void onEnable() {
        saveDefaultConfig();
        Itens itens = new Itens(this);
        companheiros = new Companheiros(this, itens);
        Menus menus = new Menus(itens, companheiros);
        Eventos eventos = new Eventos(this, itens, companheiros, menus, new Habilidades(this, companheiros));

        getCommand("pokemon").setExecutor(menus);
        getServer().getPluginManager().registerEvents(menus, this);
        getServer().getPluginManager().registerEvents(eventos, this);
        getServer().getScheduler().runTaskTimer(this, companheiros::tick, 1L, 1L);
    }

    @Override
    public void onDisable() {
        if (companheiros != null) companheiros.guardarTodos();
    }
}
