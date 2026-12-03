# Parity leftovers: MyInsta id -> (status, eclipse_impl, decision, reason). Notes: docs/agent/batches/parity-leftovers.md
MAP = {
 "secret_voice_notes": ("existing", "SecretVoiceNotes (secret_voice_notes)", "port",
                        "drops the voice item_seen report (direct_v2/visual_threads/%s/item_seen/ with voice_media, X.05ti.HCv on 457); 457 offline lookup resolved"),
 "hide_blend_visits": ("existing", "BlendVisits (hide_blend_visits)", "port",
                       "skips the UpdateBlendLastVisitedTime mutation (xdt_update_blend_last_visit_time, coroutine X.0561 case 1 on 457); 457 offline lookup resolved"),
 "download_name_format": ("existing", "download_name_template (NameTemplate)", "port",
                          "template with {user} {type} {id} {date} {time}; blank keeps the default name; NameTemplateTest"),
 "privacy_cachebatch": ("missing", "-", "defer",
                        "457 video cache is the Hero player CacheSetting (X.06tn, cache_size_in_bytes int A07, no on/off flag); whether 0 means off or unlimited is not knowable offline, so no hook yet. Needs a device trace"),
}
