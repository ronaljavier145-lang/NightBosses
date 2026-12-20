package net.nightfox.nightbosses;

import org.bukkit.Material;

enum Ability {

    APLASTAR(Material.ANVIL, "Golpe aplastante", "Salta y golpea a los que estén cerca"),
    RAYOS(Material.LIGHTNING_ROD, "Rayos", "Cae un rayo sobre los jugadores"),
    LLUVIA(Material.FIRE_CHARGE, "Lluvia de fuego", "Marca el suelo y luego explota"),
    ESBIRROS(Material.ZOMBIE_HEAD, "Esbirros", "Llama ayudantes"),
    ATRACCION(Material.FISHING_ROD, "Atracción", "Arrastra a todos hacia él"),
    VENENO(Material.SPIDER_EYE, "Veneno", "Envenena y ralentiza"),
    SALTO(Material.ENDER_PEARL, "Salto sombrío", "Aparece detrás de un jugador"),
    TUMBAS(Material.MOSSY_COBBLESTONE, "Tumbas", "Salen zombis de la tierra"),
    CRISTALES(Material.AMETHYST_SHARD, "Cristales", "Dispara rayos de cristal en línea"),
    EMBESTIDA(Material.GOAT_HORN, "Embestida", "Corre en línea recta arrasando"),
    INVOCAR(Material.SPAWNER, "Invocación", "Llama tres criaturas distintas"),
    EMPUJON(Material.PISTON, "Onda de fuerza", "Empuja y lanza por los aires"),
    LAVA(Material.LAVA_BUCKET, "Suelo de lava", "Cubre el piso de lava un momento"),
    VUELO(Material.ELYTRA, "Vuelo", "Se eleva y se aleja de los jugadores"),
    DESLIZ(Material.FEATHER, "Paso veloz", "Aparece al lado o detrás de un jugador");

    final Material icon;
    final String title;
    final String info;

    Ability(Material icon, String title, String info) {
        this.icon = icon;
        this.title = title;
        this.info = info;
    }
}
