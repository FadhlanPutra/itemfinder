package com.lann.itemfinder;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.KeyMapping.Category;
import net.neoforged.neoforge.common.util.Lazy;

public class KeyBindings {
    public static final Lazy<KeyMapping> OPEN_SEARCH = Lazy.of(() -> new KeyMapping(
            "key.itemfinder.open_search",
            InputConstants.Type.KEYSYM,
            InputConstants.KEY_Y,
            Category.MISC
        ));

    public static KeyMapping getOpenSearch() {
        return OPEN_SEARCH.get();
    }
}
