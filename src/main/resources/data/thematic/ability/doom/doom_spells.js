const SPELLS = [
    ["volley", "minecraft:slime_ball", "Hex Volley"],
    ["cage", "minecraft:lightning_rod", "Mystic Cage"],
    ["aegis", "minecraft:ender_eye", "Aegis"],
];

component(component => {
    component.traits({ wheelIcon: "minecraft:enchanted_book" });
    component.press();
    component.cooldown();
    component.wheel({ color: "#04180A", accent: "#2BE04E" }, wheel => {
        SPELLS.forEach(spell => {
            wheel.entry("doom_" + spell[0], { icon: spell[1], label: "ability.thematic.doom_" + spell[0] }, pick => {
                SPELLS.forEach(other => {
                    pick.setFlag("doom_selected_" + other[0], { value: other[0] === spell[0] });
                });
                pick.sound("minecraft:item.book.page_turn", { volume: 0.8, pitch: 0.7 });
                pick.notify(spell[2], { who: "self", color: "green" });
            });
        });
    });
});
