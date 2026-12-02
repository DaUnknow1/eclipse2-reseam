package io.github.somilkhan.instaeclipse2.utils.feature;

import static io.github.somilkhan.instaeclipse2.utils.feature.FeatureCatalog.*;

import io.github.somilkhan.instaeclipse2.R;

/**
 * Catalog entries of the MyInsta parity completion (owner decision 2026-12-02,
 * docs/agent/PARITY_COMPLETION_PLAN.md), one group per feature area.
 */
final class BatchEntries {
    private BatchEntries() {}

    static Entry[] build() {
        return flatten(
                LikeProtectEntries.build(),
                HistoryEntries.build(),
                MediaCenterEntries.build(),
                AnalyzerEntries.build(),
                AlertsEntries.build(),
                BrowseEntries.build(),
                SecurityEntries.build(),
                FoldableEntries.build(),
                ReceiptsEntries.build());
    }
}
