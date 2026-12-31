const KEYS = ["volley_count", "volley_damage", "volley_splash", "volley_cooldown",
    "cage_targets", "cage_range", "cage_arc", "cage_damage", "cage_every", "cage_duration", "cage_player_duration", "cage_cooldown",
    "aegis_duration", "aegis_cooldown", "shield", "projectile_cost", "burst_damage", "burst_radius"];

component(component => {
    let numbers = {};
    KEYS.forEach(key => {
        numbers[key] = tuned(key);
    });
    component.traits({ wheelIcon: "minecraft:enchanted_book" });
    component.press(press => {
        press.action("integrated_superheroes:doom_cast", numbers);
    });
    component.cooldown();
});
