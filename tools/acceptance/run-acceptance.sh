#!/data/data/com.termux/files/usr/bin/bash
# Eclipse 2 owner acceptance runner. Runs ON THE PHONE (Termux + root), against the real Instagram.
#
#   bash tools/acceptance/run-acceptance.sh            # all scenarios
#   bash tools/acceptance/run-acceptance.sh --no-launch # reuse the Instagram that is already open
#
# What it does: restarts Instagram, waits for the hook sweep, reads the module log, opens Home,
# Reels and a story, dumps the screen (uiautomator) and checks for the injected controls.
# It prints PASS / FAIL / MANUAL per check and writes a report to /sdcard/Download.
# It cannot judge looks or what a tap does: those are listed as MANUAL at the end.
# Needs: su (root), uiautomator, input, am (all stock Android). No Python.

PKG=com.instagram.android
OUT=/sdcard/Download/eclipse2-acceptance-$(date +%Y%m%d-%H%M%S).txt
TMP=${TMPDIR:-/data/data/com.termux/files/usr/tmp}
mkdir -p "$TMP"
NOLAUNCH=0; [ "$1" = "--no-launch" ] && NOLAUNCH=1
PASS=0; FAIL=0; MANUAL=0
say() { echo "$*" | tee -a "$OUT"; }
ok()  { PASS=$((PASS+1));   say "PASS   $*"; }
bad() { FAIL=$((FAIL+1));   say "FAIL   $*"; }
man() { MANUAL=$((MANUAL+1)); say "MANUAL $*"; }
su_() { su -c "$*" 2>/dev/null; }

: > "$OUT"
say "Eclipse 2 acceptance run  $(date)"
say "device: $(getprop ro.product.model) android $(getprop ro.build.version.release)"
VER=$(su_ "dumpsys package $PKG | grep -m1 versionName" | sed 's/.*=//')
say "instagram: ${VER:-not installed}"
[ -z "$VER" ] && { bad "Instagram is not installed"; exit 1; }
case "$VER" in 457.0.0.55.73) ok "gate build 457.0.0.55.73";; *) bad "version $VER is not the gate build (457.0.0.55.73)";; esac

LOGFILE=$(su_ "ls -t /data/data/$PKG/files/*.log 2>/dev/null | head -1")
if [ -z "$LOGFILE" ]; then say "note: no module log file yet (first launch creates it)"; fi
loglines() { [ -n "$LOGFILE" ] && su_ "cat '$LOGFILE'" || true; }

# ---- tap helpers -------------------------------------------------------------------------------
# uiautomator waits for the screen to go idle, and a playing video never does: give it a time limit,
# retry, and tell the user when the screen could not be read at all.
DUMPFAIL=0
dump() {
  local i
  : > "$TMP/dump.txt"
  for i in 1 2 3; do
    su_ "rm -f /sdcard/e2dump.xml; timeout 20 uiautomator dump /sdcard/e2dump.xml >/dev/null 2>&1; cat /sdcard/e2dump.xml" \
      | sed 's/<node/\n<node/g' > "$TMP/dump.txt"
    [ -s "$TMP/dump.txt" ] && grep -q "<node" "$TMP/dump.txt" && return 0
    sleep 2
  done
  DUMPFAIL=$((DUMPFAIL+1)); return 1
}
# center of the first node whose attributes match $1 (grep -E pattern)
center() {
  local n; n=$(grep -E "$1" "$TMP/dump.txt" | head -1) || return 1
  [ -z "$n" ] && return 1
  local b; b=$(echo "$n" | sed -n 's/.*bounds="\[\([0-9]*\),\([0-9]*\)\]\[\([0-9]*\),\([0-9]*\)\]".*/\1 \2 \3 \4/p')
  [ -z "$b" ] && return 1
  set -- $b
  echo "$(( ($1+$3)/2 )) $(( ($2+$4)/2 ))"
}
tap() { su_ "input tap $1 $2"; }
tap_desc() { dump; local c; c=$(center "content-desc=\"$1\"") || return 1; tap $c; }
has_desc() { dump; grep -qiE "content-desc=\"$1\"" "$TMP/dump.txt"; }
# Keep the last screen read for each step, and list what the screen reader can see, so a FAIL can be
# told apart from "the screen could not be read".
DUMPDIR=/sdcard/Download/eclipse2-dumps-$(date +%H%M%S)
mkdir -p "$DUMPDIR" 2>/dev/null
keep() {
  cp "$TMP/dump.txt" "$DUMPDIR/$1.txt" 2>/dev/null
  local n; n=$(grep -c "<node" "$TMP/dump.txt")
  say "       [$1] nodes read: $n; labelled controls:"
  sed -n 's/.*content-desc="\([^"]\+\)".*bounds="\(\[[0-9,]*\]\[[0-9,]*\]\)".*/\1 \2/p' "$TMP/dump.txt" | sort -u | head -25 | sed 's/^/         /' | tee -a "$OUT"
}
alive() { su_ "pidof $PKG" | grep -q .; }
screen() { su_ "wm size" | tail -1 | sed 's/.*: //'; }

# ---- 1. launch + hook sweep --------------------------------------------------------------------
if [ $NOLAUNCH -eq 0 ]; then
  say ""; say "== 1. Launch and hook sweep"
  BEFORE=$(loglines | wc -l)
  su_ "logcat -b crash -c"
  su_ "am force-stop $PKG"; sleep 2
  su_ "monkey -p $PKG -c android.intent.category.LAUNCHER 1" >/dev/null
  T0=$(date +%s); DONE=0
  while [ $(( $(date +%s) - T0 )) -lt 240 ]; do
    sleep 5
    [ -z "$LOGFILE" ] && LOGFILE=$(su_ "ls -t /data/data/$PKG/files/*.log 2>/dev/null | head -1")
    if loglines | tail -n +$((BEFORE+1)) | grep -q "hook sweep state=COMPLETE"; then DONE=1; break; fi
    alive || { bad "Instagram died while the hooks were installing"; break; }
  done
  if [ $DONE -eq 1 ]; then ok "hook sweep finished in $(( $(date +%s) - T0 )) s"; else bad "hook sweep did not finish within 240 s"; fi
  SWEEP=$(loglines | tail -n +$((BEFORE+1)) | grep "hook sweep state=" | tail -1 | sed 's/.*\] //' | cut -c1-200)
  [ -n "$SWEEP" ] && say "       $SWEEP"
fi

alive && ok "Instagram is running" || { bad "Instagram is not running"; }

# ---- 2. module log health ----------------------------------------------------------------------
say ""; say "== 2. Module log"
LOG=$(loglines | tail -n 4000)
BAD=$(echo "$LOG" | grep -c "❌")
GOOD=$(echo "$LOG" | grep -c "✅")
say "       hooks reported OK: $GOOD, reported failed: $BAD"
[ "$BAD" -eq 0 ] && ok "no hook reported a failure" || { bad "$BAD hook failure line(s):"; echo "$LOG" | grep "❌" | sed 's/^[^]]*\] //' | sort -u | head -15 | sed 's/^/       /' | tee -a "$OUT"; }
CRASH=$(su_ "logcat -d -b crash 2>/dev/null | grep -c $PKG")
[ "${CRASH:-0}" -eq 0 ] && ok "no Instagram crash in the crash buffer" || bad "Instagram crashed ${CRASH} time(s) (see: logcat -d -b crash)"

# ---- 3. Home / feed ----------------------------------------------------------------------------
say ""; say "== 3. Home feed (screen is read with uiautomator, max 20 s per read)"
tap_desc "Home" || tap_desc "Home," || true
sleep 3
for i in 1 2 3 4 5; do
  if has_desc "[^\"]*ownload[^\"]*"; then break; fi
  su_ "input swipe 600 1800 600 900 300"; sleep 2
done
if has_desc "[^\"]*ownload[^\"]*"; then ok "feed: a Download button is on screen"; else bad "feed: no Download button found after scrolling 5 times"; keep feed; fi
loglines | tail -n 2000 | grep -q "feed button floated\|feed attach:" && ok "feed: attach path ran (log)" || bad "feed: attach path never ran (log)"

# ---- 4. Reels ----------------------------------------------------------------------------------
say ""; say "== 4. Reels"
tap_desc "Reels" || tap_desc "Reels," || say "       (could not find the Reels tab)"
sleep 4
if has_desc "[^\"]*ownload[^\"]*"; then
  ok "reels: Download button on screen"
  # position check: it must sit between Share and the next control in the right rail
  SH=$(center 'content-desc="(Share|Send)[^"]*"' ) ; DL=$(center 'content-desc="[^"]*ownload[^"]*"')
  if [ -n "$SH" ] && [ -n "$DL" ]; then
    set -- $SH; SY=$2; set -- $DL; DY=$2
    [ "$DY" -gt "$SY" ] && ok "reels: button is below Share (as in MyInsta)" || bad "reels: button is not below Share (share y=$SY, download y=$DY)"
  else man "reels: could not read the Share/Download positions"; fi
else
  bad "reels: no Download button found"; keep reels
fi
loglines | tail -n 2000 | grep -q "reels button placed under share" && ok "reels: placed under Share (log)" || say "       reels: fallback position was used (log)"

# ---- 5. Story ----------------------------------------------------------------------------------
say ""; say "== 5. Story"
tap_desc "Home" || true; sleep 2
dump
SC=$(center 'content-desc="[^"]*(story|Story)[^"]*"') && { tap $SC; sleep 4; } || say "       (no story tray item found)"
if has_desc "[^\"]*ownload[^\"]*"; then ok "story: a Download button is on screen"; else bad "story: no Download button found"; keep story; fi
loglines | tail -n 2000 | grep -q "story button added" && ok "story: button attach ran (log)" || bad "story: button attach never ran (log)"
alive && ok "Instagram still running after the story" || bad "Instagram died while opening a story"
su_ "input keyevent 4"; sleep 1

if [ $DUMPFAIL -gt 0 ]; then
  say ""; say "note: uiautomator could not read the screen $DUMPFAIL time(s) (playing video keeps it busy);"
  say "      the screen checks above that say FAIL may be this, not a missing button."
fi

# ---- 6. what only a person can judge -----------------------------------------------------------
say ""; say "== 6. Needs the owner (one pass, ~5 minutes)"
man "Tap the Reels Download button on one reel: a file appears in Downloads."
man "Tap the feed Download button on one post: a file appears in Downloads."
man "Hold Search: the Eclipse menu opens; check icons and List/Grid."
man "Open any story and tap its Download button: a file appears in Downloads."

say ""
say "SUMMARY pass=$PASS fail=$FAIL manual=$MANUAL"
say "report: $OUT"
[ "$FAIL" -eq 0 ]
