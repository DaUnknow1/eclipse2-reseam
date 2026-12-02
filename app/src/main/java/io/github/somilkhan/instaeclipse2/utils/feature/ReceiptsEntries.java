package io.github.somilkhan.instaeclipse2.utils.feature;

import static io.github.somilkhan.instaeclipse2.utils.feature.FeatureCatalog.*;

import io.github.somilkhan.instaeclipse2.R;

/** Read-receipt and presence extras of the parity completion (ghost mode companions). */
final class ReceiptsEntries {
    private ReceiptsEntries() {}

    static Entry[] build() {
        return flatten(
                hook("InteractionReceipts",
                        bool("seen_after_reacting", S_GHOST, R.string.cat_seen_after_reacting, R.string.cat_seen_after_reacting_s, R.drawable.ic_ui_heart),
                        bool("story_seen_after_interaction", S_GHOST, R.string.cat_story_seen_after_interaction, R.string.cat_story_seen_after_interaction_s, R.drawable.ic_ui_story_ring)));
    }
}
