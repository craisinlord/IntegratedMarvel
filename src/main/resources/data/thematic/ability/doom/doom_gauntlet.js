component(component => {
    component.traits({ wheelIcon: "minecraft:emerald" });
    component.visual("thematic:beam", { style: "torch", from: "right_hand", when: { flag: "doom_plasma" }, length: 48, glowSize: 0.8, color: "#1FD640", coreColor: "#E8FFEC", rings: 4, diamonds: 8 });

    component.hold(hold => {
        hold.action("integrated_superheroes:doom_gauntlet", {
            range: tuned("radius"),
            damage: tuned("damage"),
            bolt_every: tuned("bolt_every"),
            bolt_splash: tuned("bolt_splash"),
            beam_damage: tuned("beam_damage"),
            beam_charge: tuned("beam_charge"),
            beam_cooldown: tuned("beam_cooldown"),
            sigil_duration: tuned("sigil_duration"),
            sigil_damage: tuned("sigil_damage"),
            sigil_radius: tuned("sigil_radius"),
            sigil_bonus: tuned("sigil_bonus")
        });
        hold.then("firing");
    });

    component.phase("firing", firing => {
        firing.animation("thor_beam_aim");
        firing.on("release", release => release.then("ready"));
        firing.onExit(exit => {
            exit.action("integrated_superheroes:doom_gauntlet_stop");
            exit.stopAnimation("thor_beam_aim");
        });
    });
});
