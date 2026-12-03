// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.instagram.media.download

import app.reseam.instagram.download.bindings.DownloadOption
import app.reseam.instagram.download.bindings.FeedMenuOption
import app.reseam.instagram.download.bindings.MediaDownloader
import app.reseam.instagram.download.bindings.MediaMeta
import app.reseam.instagram.refs.bindings.User
import app.reseam.instagram.settings.DownloadSettings
import app.reseam.instagram.settings.Eclipse2DownloadSettings
import app.reseam.instagram.settings.InstagramStrings
import app.reseam.patch.PatchRuntime
import app.reseam.patch.Type
import app.reseam.patch.after
import app.reseam.patch.before
import app.reseam.patch.patch
import app.reseam.patch.settings.gate
import app.reseam.patch.settings.section
import app.reseam.patches.instagram.InstagramPatchStrings
import app.reseam.patches.instagram.core.FRAGMENT_ACTIVITY
import app.reseam.patches.instagram.core.INSTAGRAM
import app.reseam.patches.instagram.core.MEDIA_OPTION
import app.reseam.patches.instagram.core.instagramSettings
import app.reseam.patches.instagram.internal.InstagramMediaGraph
import app.reseam.patches.instagram.refs.mediaRefs
import app.reseam.patches.instagram.refs.userRefs

private const val MEDIA = "com.instagram.feed.media.Media"
val downloadMedia = patch(InstagramPatchStrings.downloadMedia) {
    description(InstagramPatchStrings.downloadMediaDescription)
    compatibleWith(INSTAGRAM)
    dependsOn(mediaRefs)
    dependsOn(userRefs)
    settings(
        instagramSettings,
        section(
            InstagramStrings.sectionDownloads,
            DownloadSettings.folder,
            DownloadSettings.showToast,
            Eclipse2DownloadSettings.enablePostDownload,
            Eclipse2DownloadSettings.enableReelDownload,
            Eclipse2DownloadSettings.enableStoryDownload,
            Eclipse2DownloadSettings.downloaderUsernameFolder,
            Eclipse2DownloadSettings.downloaderAddTimestamp,
        ),
    )

    execute {
        installFeedMenuClick()
        installFeedMenuItem()
        installFeedSimplifiedMenu()
        // The reels more-options helper moved in 457; a miss must not take the feed and story
        // downloads down with it.
        runCatching {
            installReelsMenuItem()
            installReelsMenuClick()
        }.onFailure { log.warn("Reels download menu skipped: ${it.message}") }
        installStoryMenu()
        implementMediaMeta()
        FeedMenuOption.option.implement {
            returnValue(param(0).cast(InstagramMediaGraph.feedMenuRow.descriptor).fieldOfType(MEDIA_OPTION))
        }
        FeedMenuOption.setLabel.implement {
            param(0).cast(InstagramMediaGraph.feedMenuRow.descriptor).set(InstagramMediaGraph.feedMenuRowLabel, param(1))
            returnVoid()
        }
        DownloadOption.isDownload.implement {
            whenEqual(param(0), enumValue(MEDIA_OPTION, "DOWNLOAD")) { returnTrue() }
            returnFalse()
        }
    }
}

private fun PatchRuntime.installFeedMenuClick() {
    val graph = InstagramMediaGraph
    gate(Eclipse2DownloadSettings.enablePostDownload) {
        graph.feedClickHandler.before {
        val handler = thisObject
        val mediaValue = call(graph.feedMediaGetter, handler)
        val contextValue = handler.fieldOfType(FRAGMENT_ACTIVITY)
        val currentIndex = handler.field(graph.feedCarouselIndex)
        val handled = MediaDownloader.handleFeedMenuClick(mediaValue, param(0), contextValue, currentIndex)
            whenTrue(handled) {
                returnVoid()
            }
        }
    }
}

private fun PatchRuntime.installFeedMenuItem() {
    val graph = InstagramMediaGraph
    val label = resources.addString("reseam_download", "Download")?.toInt()
        ?: error("Could not add download label")
    gate(Eclipse2DownloadSettings.enablePostDownload) {
        graph.feedMenuAppendRow.after {
        val option = enumValue(MEDIA_OPTION, "DOWNLOAD")
        whenFalse(MediaDownloader.hasDownloadOption(param(5), option)) {
            call(graph.feedMenuAddItem, option, param(2), param(3), param(5), int(label))
        }
            MediaDownloader.labelDownloadOption(param(5), option)
        }
    }
}

private fun PatchRuntime.installFeedSimplifiedMenu() {
    gate(Eclipse2DownloadSettings.enablePostDownload) {
        InstagramMediaGraph.feedSimplifiedAllowedOptions.after {
            returnValue(MediaDownloader.withDownloadOption(result, enumValue(MEDIA_OPTION, "DOWNLOAD")))
        }
    }
}

private fun PatchRuntime.installReelsMenuClick() {
    val graph = InstagramMediaGraph
    gate(Eclipse2DownloadSettings.enableReelDownload) {
        graph.reelsClickHandler.before {
        whenEqual(param(0), enumValue(MEDIA_OPTION, "DOWNLOAD")) {
            val mediaValue = thisObject.fieldOfType(MEDIA)
            val contextValue = thisObject.fieldOfType(FRAGMENT_ACTIVITY)
                MediaDownloader.downloadMedia(mediaValue, contextValue)
                returnVoid()
            }
        }
    }
}

private fun PatchRuntime.installReelsMenuItem() {
    val row = InstagramMediaGraph.reelsRowAdder
    gate(Eclipse2DownloadSettings.enableReelDownload) {
        row.after {
            val menu = param(2)
            whenTrue(MediaDownloader.claimReelsMenu(menu)) {
                thisObject.call(row, param(0), enumValue(MEDIA_OPTION, "DOWNLOAD"), menu, param(3))
            }
        }
    }
}

private fun PatchRuntime.installStoryMenu() {
    val graph = InstagramMediaGraph
    gate(Eclipse2DownloadSettings.enableStoryDownload) {
        graph.storyLabelArrays.forEach {
            after { returnValue(MediaDownloader.appendStoryDownload(result)) }
        }
        graph.storyDispatchers.forEach {
            before {
                val matched = MediaDownloader.isStoryDownload(lastParam)
                whenTrue(matched) {
                    MediaDownloader.downloadStory(paramOfType(graph.storyActionSheet.descriptor))
                    returnVoid()
                }
            }
        }
    }
}

private fun PatchRuntime.implementMediaMeta() {
    val graph = InstagramMediaGraph
    MediaMeta.username.implement {
        whenNotNull(param(0)) {
            returnValue(User.username(User.fromMedia(param(0))))
        }
        returnNull()
    }
    MediaMeta.reelItemMedia.implement {
        returnValue(param(0).cast(graph.reelItemClass.descriptor).field(graph.reelItemMediaField))
    }
    MediaMeta.storyOwnerReelItem.implement {
        returnValue(param(0).cast(graph.storyActionSheet.descriptor).fieldOfType("com.instagram.model.reels.ReelItem"))
    }
    MediaMeta.storyOwnerContext.implement {
        returnValue(param(0).cast(graph.storyActionSheet.descriptor).fieldOfType(Type.Activity))
    }
}
