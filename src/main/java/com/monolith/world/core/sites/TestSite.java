package com.monolith.world.core.sites;

import com.monolith.world.core.*;
import static com.monolith.world.core.Canvas.*;

/** Something to try the builder's hands on. */
public class TestSite extends Site {
    public TestSite(int x, int z, int rot) {
        this.x = x; this.z = z; this.rot = rot; id = "test"; name = "Проба"; type = "test"; hu = 120; hv = 90; y = Geo.SEA + 5;
        pad(-hu, -hv, hu, hv, 0, 30, P.CONC, B.STONE);
        basin(40, -80, 110, -30, 12);
    }
    @Override protected void build(Canvas c) {
        Kit.Style a = new Kit.Style().wall(P.BRICKS, P.SMOOTH).win(2, 3, P.PANE).door(Kit.DOOR).roof(1, P.DEEP_TILES, "deepslate_tile_stairs[facing=%s]");
        Kit.house(c, -100, -70, -88, -58, 0, 2, a, 1, S);
        Kit.Style b = new Kit.Style().wall(P.LGRAY, P.WHITE).win(2, 3, P.PANE).roof(0, P.PLATE, null); b.balcony = true;
        Kit.house(c, -80, -75, -64, -45, 0, 5, b, 2, S);
        Kit.Style m = new Kit.Style().wall(P.BUNKER, P.BUNKER).win(1, 3, P.ARMOR_PANE);
        Kit.house(c, -55, -70, -35, -55, 0, 2, m, 3, S);
        Kit.hangar(c, -100, -30, -60, 0, 0, 12, P.CONC, P.PLATE, E, true);
        Kit.hangar(c, -50, -30, -20, 10, 0, 10, P.OLIVE, P.PLATE, S, true);
        Kit.shed(c, -10, -70, 25, -45, 0, 8, P.TERRA_CYAN, P.STEEL_FLOOR, P.SMOOTH, 4 | 2, 9, 6);
        Kit.tank(c, -95, 30, 0, 7, 10, P.WHITE, P.RED); Kit.tank(c, -75, 30, 0, 5, 8, P.LGRAY, P.BLUE); Kit.sphere(c, -55, 32, 0, 6, P.WHITE);
        Kit.chimney(c, -30, 35, 0, 40, 3.5); Kit.cooling(c, 0, 45, 0, 34, 14); Kit.mast(c, 30, 30, 0, 44);
        Kit.watchtower(c, 50, 30, 0, 9, P.SPRUCE_LOG, P.SPRUCE, P.DARK_OAK); Kit.control(c, 70, 30, 0, 18, P.CONC, P.GLASS_CYAN); Kit.radome(c, 95, 30, 0, 8, 6);
        Kit.runway(c, -110, 110, 60, 84, 0); Kit.helipad(c, 20, 0, 0); Kit.containers(c, 40, -20, 100, 10, 0, 5); Kit.crane(c, 60, 75, -24, 0, 18, 10);
        Kit.pillbox(c, -10, -10, 0, 4, S); Kit.nest(c, 5, -20, 0, 3, S); Kit.tent(c, -15, 10, -5, 22, 0, P.CANVAS_OLIVE); Kit.fenceBox(c, -118, -88, 118, 88, 0, 3, P.CHAIN_FENCE, P.CONC_WALL);
        for (int i = 0; i < 5; i++) Kit.tree(c, -110 + i * 7, 50, 0, i, 9);
        Kit.street(c, -110, 12, 110, 18, 0, true); Kit.lamp(c, 0, 20, 0, 5); Kit.flag(c, 10, 20, 0, 9, P.WHITE, P.BLUE, P.RED);
    }
}
