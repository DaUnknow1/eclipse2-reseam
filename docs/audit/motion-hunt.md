# Companion app motion audit — animation lifecycle, jank, reduced motion

Branch: `wip/atlas-9174-verify` · read-only audit · no source files modified.
Snapshot: `9e734eb6` (HEAD while this audit was written; line numbers may drift if other
sessions touch the tree).

Scope: motion code in the companion app only — `MainActivity`, `fragments/`, `ui/glass/`,
`res/anim/`, `res/interpolator/` (none exist). Views only, no Compose. Cross-referenced
against `docs/audit/companion-ui-slop.md`; findings already there are not re-litigated.

Method: read every animator/frame loop in scope, then checked for (a) animators started on
detached or soon-to-be-detached views, (b) listeners/animators never cancelled on detach,
fragment destroy or pause, (c) per-frame allocation or layout work, (d) checks for
`Motion.reduceMotion()` (system) **and** `Appearance.screenAnimations()` (app setting) **and**
`Motion.scaledDuration()` (app speed), (e) enter/exit continuity and competing animators.

## Counts

| Severity | Findings |
|---|---|
| HIGH (dropped frames / feel-breaking) | 1 |
| MEDIUM (noticeably wrong, lifecycle bug) | 4 |
| LOW (polish / consistency / dead code) | 8 |

Checks that came back clean: `MainActivity` cancels the splash timeline, Glass entrance,
tab reveal and Material entrance on stop/destroy; `GlassNavPill` cancels its Choreographer
loop on detach and stop; `WavyProgressView` cancels on detach; `LoggingFragment` stops its
spinner on pause/hidden/destroy; `HomeFragment` pauses the launch blob and marquee on pause;
`GlassSegmentedControl` cancels both animators on detach; `GlassSheet` cancels the exit
animator on stop.

---

# HIGH

## H-1 · TabReveal allocates a new RenderEffect for every view on every frame

`ui/glass/TabReveal.java:161-208` (update listener), specifically `:174-195`

```java
if (effectsEnabled[0] && rim != null) {
    rim.setFloatUniform("radius", r[0]);
    ...
    page.setRenderEffect(RenderEffect.createRuntimeShaderEffect(rim, "content")); // every frame
}
for (View o : old) {
    ...
    if (b >= 0.5f) e = RenderEffect.createBlurEffect(b, b, Shader.TileMode.CLAMP);  // every frame
    if (push != null) {
        ...
        RenderEffect pe = RenderEffect.createRuntimeShaderEffect(push, "content");  // every frame
        e = e == null ? pe : RenderEffect.createChainEffect(e, pe);                // every frame
    }
    o.setRenderEffect(e);                                                          // every frame
}
```

**Bug.** On API 31+ (blur) and 33+ (runtime shaders) this runs for ~54 frames of a 900 ms
reveal on every Glass tab switch. Each `RenderEffect` is a fresh object, `createChainEffect`
allocates another, and assigning a *new* effect to a RenderNode every frame forces the
render pipeline to be rebuilt rather than just re-parameterised. The uniforms
(`radius`, `amount`) are the only thing that actually changes.

**User-visible effect.** Dropped frames / stutter exactly during the tab change, worst on
mid-range devices and when the outgoing page is large. The wave is the app's signature
transition, so the jank is very visible. (The shader *fallback* path is handled correctly
by `effectsEnabled[0]`, so this is purely a cost issue.)

**Fix.** Build the effects once per reveal and only update uniforms per frame:
- Create the rim effect once after the first `rim` uniforms are set, or keep a single
  `RenderEffect` and call `setRenderEffect` only when the effect object would change
  (it never does for `rim`; only its uniforms change).
- For the old page, create `blur` + `push` once per reveal with a fixed chain, and animate
  the *uniforms* (`push.setFloatUniform("radius"/"amount")`); a blur radius cannot be
  uniform-driven, so quantise it to a few steps (e.g. 4 discrete blur radii over the
  reveal) and only re-set the effect when the step changes.
- Verify with `adb shell dumpsys gfxinfo` before/after on the same device.

---

# MEDIUM

## M-1 · GlassSheet's enter animator is untracked, so it fights the exit animator

`ui/glass/GlassSheet.java:205-233` (`playEnter`) and `:236-267` (`dismiss`)

```java
ObjectAnimator enter = ObjectAnimator.ofFloat(sheetContent, View.TRANSLATION_Y, h * 1.15f, 0f);
...
enter.addListener(new AnimatorListenerAdapter() {
    @Override public void onAnimationEnd(Animator animation) { sheetContent.setTranslationY(0f); }
    @Override public void onAnimationCancel(Animator animation) { sheetContent.setTranslationY(0f); }
});
enter.start();          // local variable, never stored
...
public void dismiss() {
    ...
    exitAnimator = ObjectAnimator.ofFloat(sheetContent, View.TRANSLATION_Y,
            sheetContent.getTranslationY(), sheetContent.getHeight() * 1.15f);
    ...
    exitAnimator.start();
}
```

**Bug.** `enter` is not a field and is never cancelled. If the user dismisses the sheet
during the 550 ms enter, both animators write `TRANSLATION_Y` on the same view each frame.
When `enter` finishes it sets `translationY = 0`; depending on callback order that value can
be the one drawn for a frame before the exit animator overwrites it. `onStop()` only
cancels `exitAnimator`, so a sheet dismissed quickly can also leave the enter animator
running on a detached view.

**User-visible effect.** A one-frame "pop back up" flicker of the sheet while it is sliding
away (most reproducible by opening and immediately dismissing a sheet), and wasted frames
after the dialog is gone.

**Fix.** Store the enter animator in a field (`enterAnimator`), cancel it at the top of
`dismiss()` and in `onStop()`, and set `translationY` explicitly before starting the exit
(`exitAnimator = ...ofFloat(sheetContent, TRANSLATION_Y, sheetContent.getTranslationY(), ...)`).
Drop the `onAnimationEnd` reset in the enter listener (the sheet is at 0 by definition when
the enter completes) so a stale callback can never move the sheet.

## M-2 · IosSwitch springs are never cancelled on detach and ignore the app's animation switch

`ui/glass/IosSwitch.java:113-118` (spring creation), `:154-167` (`animateTo`), `:180-189`
(`setPressedVisual`) — there is **no** `onDetachedFromWindow` override.

```java
posSpring = new SpringAnimation(this, POS).setSpring(new SpringForce()
        .setStiffness(700f).setDampingRatio(0.72f));
...
if (Motion.reduceMotion() || !isAttachedToWindow() || getWindowVisibility() != VISIBLE) {
    posSpring.cancel(); ...
} else {
    posSpring.animateToFinalPosition(target * 1000f);
}
```

**Bug.** `IosSwitch` is used in RecyclerView rows (`res/layout/item_feature.xml:90`,
`item_feature_tile.xml:93`) and other list screens. `SpringAnimation` is not cancelled when
the row is recycled or the screen is destroyed; the spring keeps running against a detached
view until it settles. `setPressedVisual` doesn't even check attachment. Separately, both
springs only consult `Motion.reduceMotion()` (system animator scale): a user who turned
off Screen animations in Appearance still gets the knob spring, unlike every other glass
widget, and the springs ignore `Motion.scaledDuration`/the speed setting.

**User-visible effect.** Knob animation continuing on off-screen recycled rows (battery /
jank during fast scrolling), and a switch that still animates after the user disabled app
animations.

**Fix.** Add `onDetachedFromWindow()` that calls `posSpring.cancel(); pressSpring.cancel();`,
gate both `animateTo` and `setPressedVisual` on
`Appearance.screenAnimations(getContext()) && !Motion.reduceMotion()`, and scale the spring
stiffness by `Appearance.motionSpeed()` (or snap when the app speed is not 100%).

## M-3 · Material entrance leaves invisible views clickable and is not cancelled on tab switch

`MainActivity.java:1099-1141`

```java
private void animateEntrance(View v, float dy, long delayMs) {
    materialEntranceViews.add(v);
    v.setAlpha(0f);
    v.setTranslationY(dy);
    v.animate().alpha(1f).translationY(0f)
            .setStartDelay(delayMs)
            ...
}
```

**Bug.** Children are set to `alpha = 0` and given a stagger delay (up to
`N × 50 ms`) but remain enabled and hit-testable, so a tap in that window activates an
invisible button. The Glass counterpart guards this with a full-screen skip overlay
(`CompanionEntrance.java:140-147`); the Material path has no equivalent guard. Also
`materialEntranceGeneration` is only bumped in `finishMaterialEntrance()`, which is only
called from `onStop()` — a tab switch during the entrance keeps it running on the hidden
page (`showTab()` never cancels it).

**User-visible effect.** Tapping a blank area right after cold start triggers a feature
row/nav item the user cannot see; after a fast tab switch the entrance can replay or leave
a half-faded page when returning.

**Fix.** Disable touch during the stagger (`v.setEnabled(false)` / an overlay like the Glass
entrance), or animate with a `ViewPropertyAnimator` on a wrapper that doesn't take touches;
and call `finishMaterialEntrance()` from `showTab()` (like `cancelPendingEntrance()`), not
only from `onStop()`.

## M-4 · Infinite blob rotations keep running when the fragment is paused

`fragments/HelpFragment.java:199-210` (`startAboutBlobRotation`) and
`fragments/FeaturesFragment.java:2016-2028` (`startHeaderBlobRotation`)

Both start `ObjectAnimator.ofFloat(blob, View.ROTATION, 0f, 360f)` with
`setRepeatCount(INFINITE)` and stop it only in `onHiddenChanged`/`onDestroyView`.
`HelpFragment` has no `onPause` at all; `FeaturesFragment.onPause()` (`:4263`) cancels IPC
replies but not `headerBlobAnimator`.

**Bug.** When the app goes to the background (or another activity covers MainActivity)
the 14-second infinite rotation keeps ticking on every frame.

**User-visible effect.** Wasted CPU/GPU and battery while the app is not visible; the
inconsistency with `HomeFragment`, which explicitly pauses its launch blob
(`HomeFragment.java:402-406`), shows this was intended to be handled.

**Fix.** Stop the blob in `onPause()` and restart it in `onResume()` (or `onStart`/
`onStop`), mirroring `HomeFragment.startLaunchBlobRotation`/`stopAboutBlobRotation`.

---

# LOW

## L-1 · Nav pill and icon gestures ignore the app animation-speed setting
`ui/glass/GlassNavPill.java:612-630` and `ui/glass/HyperSpringIcons.java:69-95`

`onFrame()` divides `dt` by `ValueAnimator.getDurationScale()` (system) but not by
`Appearance.motionSpeed()`; `HyperSpringIcons` does the same. Every other animator uses
`Motion.scaledDuration()`.
**Effect:** with speed 50% or 150% the bottom pill still moves at 100% while the pages
around it are slower/faster.
**Fix:** multiply `dt` by `Appearance.motionSpeed()` (and skip the gesture entirely when
`Appearance.screenAnimations()` is off) in both places.

## L-2 · `viewTogglePulse` is not cancelled when the view is destroyed
`fragments/FeaturesFragment.java:1918-1948`; `onDestroyView()` at `:4234`

The 300 ms `ValueAnimator` holds the `ImageButton` through its update listener. It is
cancelled on the next toggle but not in `onDestroyView`/`onPause`.
**Effect:** up to 300 ms of animation on a detached button when leaving the screen mid-pulse.
**Fix:** `if (viewTogglePulse != null) { viewTogglePulse.cancel(); viewTogglePulse = null; }`
in `onDestroyView()`.

## L-3 · Appearance page animates a hierarchy that may already be replaced
`ui/glass/AppearanceActivity.java:105-146`

Every tap calls `applyAppearance()` → `inflateContent()`, which adds an
`OnGlobalLayoutListener` on the new scroll view that animates the preview, all
`appearance_selected_swatch` views and all `appearance_check` views. A second tap before
the first layout replaces the hierarchy; the earlier listener is never removed and its
captured views are detached, and each tap re-animates every check/swatch rather than the
changed one.
**Effect:** animation sometimes never plays (listener on a detached tree) and always
re-animates the whole page.
**Fix:** keep one listener/generation field, remove it on the next `inflateContent()` and in
`onDestroy()`, and animate only the view for the changed setting.

## L-4 · Segmented thumb width changes instantly while only its position animates
`ui/glass/GlassSegmentedControl.java:214-243`

```java
if (lp.width != width) { lp.width = width; thumb.setLayoutParams(lp); } // requestLayout
...
thumbAnimator = ObjectAnimator.ofFloat(thumb, View.TRANSLATION_X, ...);
```

**Effect:** on a label change the capsule pops to a new width and only then slides, which
reads as two separate motions on a frequently tapped control; the layout write also forces
a layout in the same frame the animation starts.
**Fix:** animate the width together with `translationX` (or use a single
`ValueAnimator` updating both), and set the layout params once on size change rather than
on every selection.

## L-5 · About-dialog entrance animators are never cancelled
`fragments/FeaturesFragment.java:3953-3972`

`halo`, `icon` and five staggered views start `ViewPropertyAnimator`s right after
`GlassDialogs...show()`. Closing the dialog within ~520 ms leaves the animators running on
detached views and lets the stagger continue invisibly.
**Effect:** minor wasted frames; no visual glitch (the dialog is gone).
**Fix:** keep the animators/dialog reference and cancel in the dialog's dismiss listener.

## L-6 · Tab switch draws a full page into a bitmap synchronously
`MainActivity.java:430` + `:522-541` (`snapshotPage`)

`page.draw(canvas)` on a software Canvas runs on the main thread before every Glass tab
switch, bounded to 1600 px but still proportional to the page's content.
**Effect:** an extra main-thread hitch at the start of the reveal, adding to H-1.
**Fix:** cache the previous tab's snapshot while it is visible (or reuse a
`PixelCopy`/hardware bitmap), or draw only the visible viewport rect.

## L-7 · Dead motion resources
`res/anim/ie_fade_in.xml`, `res/anim/ie_fade_out.xml`

Neither is referenced from Java or XML (the app uses `android:windowAnimationStyle=@null`
in `themes.xml:168` and animates in code). `ie_fade_in` also mixes a 220 ms alpha with a
260 ms translate under one interpolator.
**Effect:** dead resources that invite someone to reuse inconsistent motion.
**Fix:** delete both, or wire them to activity transitions with a single duration.

## L-8 · Toast entrance ignores reduced motion and has no exit
`utils/toast/IeToast.java:127-132` (adjacent to the audited scope)

```java
card.setAlpha(0f);
card.setTranslationY(14 * d);
toast.show();
card.animate().alpha(1f).translationY(0f).setDuration(220).start();
```

The ordering issue from `companion-ui-slop.md` P1-10 is fixed (`toast.show()` now precedes
the animation), but the animation still ignores `Appearance.screenAnimations()` /
`Motion.reduceMotion()` / `Motion.scaledDuration()`, and the toast disappears with no exit
animation (system toast lifetime).
**Effect:** motion for users who disabled it; abrupt disappearance.
**Fix:** gate on the same two checks, use `Motion.scaledDuration(220)`, and if continuity
matters, keep the toast view and animate it out before hiding.

---

# Reduce-motion / speed coverage matrix

| Surface | System reduce motion | App screen animations | App speed |
|---|---|---|---|
| MainActivity tab/splash/entrance | yes | yes | yes |
| TabReveal | yes | yes | yes (duration) |
| GlassSheet | yes | yes | yes |
| GlassSegmentedControl | yes | yes | yes |
| GlassPress | yes | yes | yes |
| WavyProgressView | yes | yes | yes |
| CompanionEntrance | yes | yes | yes |
| HomeFragment blob / marquee | yes | blob yes, marquee **no** | blob yes |
| HelpFragment / FeaturesFragment blob | yes | yes | yes |
| IosSwitch | yes | **no** | **no** |
| GlassNavPill springs / HyperSpringIcons | yes | yes (pill) | **no** |
| IeToast | **no** | **no** | **no** |

---

# Missed opportunities (additive, not bugs)

1. `GlassRingView.setProgress()` snaps the privacy arc; animating it (200-300 ms
   `Motion.EMPHASIZED`) would make toggling a privacy switch read as one event.
2. The v6 privacy toggle circles swap with no transition (`HomeFragment.bindV6Toggle`);
   a 120 ms scale/colour crossfade would match the IosSwitch springs elsewhere.
3. `IosSwitch` animates the knob but changes the track colour instantly; cross-fading the
   track colour with the same spring progress would remove the "knob arrives, colour was
   already there" mismatch.
4. `GlassPress` is only attached to the three Home action pills; Glass feature rows/cards
   have no press feedback (related to P1-8 in `companion-ui-slop.md`).

---

# Suggested order

1. H-1 (per-frame RenderEffect) + L-6 (snapshot draw): the tab switch is the most-seen motion.
2. M-1 (sheet enter/exit race), M-2 (IosSwitch lifecycle), M-3 (Material entrance).
3. M-4 + L-1 (lifecycle/speed consistency), L-2, L-3, L-4.
4. L-5, L-7, L-8 and the missed opportunities.

Already covered by `docs/audit/companion-ui-slop.md` (not repeated here): P2-6 (motion
literals), P2-36 (duplicated spring math), P2-39 (IosSwitch per-frame shader), P2-42
(AppearanceActivity full rebuild), P2-43 (900 ms reveal, 550 ms sheet, 1400 ms icons, 8 ms
self-scheduling), P2-44 (Wavy hardware layer), P1-10 (toast show order).
