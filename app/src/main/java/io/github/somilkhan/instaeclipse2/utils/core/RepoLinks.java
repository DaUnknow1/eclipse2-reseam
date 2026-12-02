package io.github.somilkhan.instaeclipse2.utils.core;

import io.github.somilkhan.instaeclipse2.BuildConfig;

/**
 * All links to this project's GitHub repository. The owner/name lives in exactly one place,
 * {@code BuildConfig.GITHUB_REPO} (set in app/build.gradle); everything else is derived here.
 *
 * <p>InstaEclipse was created by ReSo7200; credit links to the original author stay literal
 * and must not be routed through this class.
 */
public final class RepoLinks {

    /** "owner/name", e.g. somilkhan/Eclipse-2. */
    public static final String REPO = BuildConfig.GITHUB_REPO;

    public static final String REPO_URL = "https://github.com/" + REPO;
    public static final String ISSUES_URL = REPO_URL + "/issues";
    public static final String NEW_ISSUE_URL = REPO_URL + "/issues/new/choose";
    public static final String CONTRIBUTORS_URL = REPO_URL + "/graphs/contributors";
    public static final String RELEASES_LATEST_URL = REPO_URL + "/releases/latest";
    public static final String RELEASES_URL = REPO_URL + "/releases";
    /** GitHub REST endpoint for this repo's releases (A11: api.github.com, hard-coded repo only). */
    public static final String API_RELEASES_URL = "https://api.github.com/repos/" + REPO + "/releases?per_page=10";
    /** Official community (Requirement #5). */
    public static final String DOCS_URL = REPO_URL + "/tree/main/docs";
    public static final String MAINTAINERS_URL = REPO_URL + "/blob/main/MAINTAINERS.md";
    public static final String ORIGINAL_AUTHOR_URL = "https://github.com/ReSo7200";
    public static final String MAINTAINER_URL = "https://github.com/somilkhan";
    public static final String TELEGRAM_URL = "https://t.me/Eclipse2discussion";
    /** Update checker manifest, served from the default branch. */
    public static final String VERSION_JSON_URL =
            "https://raw.githubusercontent.com/" + REPO + "/refs/heads/main/version.json";

    private RepoLinks() {}
}
