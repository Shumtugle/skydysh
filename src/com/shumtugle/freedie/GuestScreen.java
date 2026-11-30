package com.shumtugle.freedie;

import android.content.res.AssetManager;

/**
 * The guest game's renderer inside another's: its own shaders and passes, drawn onto a part of
 * the screen after the other has drawn its frame. GL thread only; made again with the context.
 */
public final class GuestScreen {
    private Gfx gfx;
    private AssetManager assets;

    /** The context is new: everything of the renderer's made again before it next draws. */
    public void lost(AssetManager assets) {
        this.assets = assets;
        gfx = null;
    }

    /** The guest's last frame onto the screen: from (x0, y0) (its bottom left corner), so wide and high. */
    public void render(Guest g, int x0, int y0, int w, int h) {
        if (g == null || !g.drawn() || assets == null) return;
        if (gfx == null) {
            gfx = new Gfx();
            gfx.create(assets);
        }
        gfx.draw(g.list, x0, y0, w, h);
    }
}
