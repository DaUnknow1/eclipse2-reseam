package io.github.somilkhan.instaeclipse2.utils.feature;

import static io.github.somilkhan.instaeclipse2.utils.feature.FeatureCatalog.*;

import io.github.somilkhan.instaeclipse2.R;

/** Catalog entries of the Analyzer parity batch. Wrap account-risky entries in {@code risky(...)}. */
final class AnalyzerEntries {
    private AnalyzerEntries() {}

    static Entry[] build() {
        return flatten(new Entry[0]);
    }
}
