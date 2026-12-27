package kr.toxicity.hud.bootstrap.bukkit;

import kr.toxicity.hud.api.BetterHud;
import kr.toxicity.hud.api.adapter.*;
import kr.toxicity.hud.api.player.*;
import kr.toxicity.hud.api.configuration.HudObject;
import java.util.*;
import java.util.function.BiConsumer;

// Main-thread snapshots from Typewriter. Only JDK types cross the plugin class loaders.
// The provider lives for the lifetime of BetterHud, including Typewriter reloads.
public final class QuestMarkers implements BiConsumer<String,Map<UUID,Map<Integer,double[]>>> {
    private static final QuestMarkers INSTANCE = new QuestMarkers();
    public static QuestMarkers instance() { return INSTANCE; }
    private final BetterHud hud = BetterHud.getInstance();
    private volatile Map<UUID,List<PointedLocation>> targets = Map.of();
    private final Map<UUID,Set<HudObject>> borrowed = new HashMap<>();

    private QuestMarkers() {
        hud.getPlayerManager().addLocationProvider(p -> targets.getOrDefault(p.uuid(),List.of()));
    }

    @Override public void accept(String world, Map<UUID,Map<Integer,double[]>> snapshot) {
        var next = new HashMap<UUID,List<PointedLocation>>();
        var level = new WorldWrapper(world);
        snapshot.forEach((id,slots) -> {
            var player = hud.getPlayerManager().getHudPlayer(id);
            if(player == null || slots.isEmpty()) return;
            var points = new ArrayList<PointedLocation>();
            slots.forEach((slot,xyz) -> {
                if(slot<1 || slot>6 || xyz.length!=3) throw new IllegalArgumentException("Invalid quest marker");
                var loc = new LocationWrapper(level,xyz[0],xyz[1],xyz[2],0,0);
                points.add(new PointedLocation(PointedLocationSource.GPS,"kantris_quest_"+slot,
                    slot==1 ? "marker" : "marker"+slot,loc));
            });
            next.put(id,List.copyOf(points));
            show(player,hud.getCompassManager().getCompass("kantris_compass"));
            show(player,hud.getHudManager().getHud("kantris_huds"));
        });
        targets = Map.copyOf(next);
        borrowed.entrySet().removeIf(entry -> {
            if(next.containsKey(entry.getKey())) return false;
            var player = hud.getPlayerManager().getHudPlayer(entry.getKey());
            if(player!=null) entry.getValue().forEach(obj -> obj.remove(player));
            return true;
        });
    }
    private void show(HudPlayer p,HudObject obj) {
        if(obj!=null && !p.getHudObjects().containsKey(obj.identifier()) && obj.add(p))
            borrowed.computeIfAbsent(p.uuid(),k->new HashSet<>()).add(obj);
    }
}
