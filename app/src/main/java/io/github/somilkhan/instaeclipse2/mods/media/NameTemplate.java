package io.github.somilkhan.instaeclipse2.mods.media;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

/**
 * Download file name template (catalog key {@code download_name_template}): {@code {user}},
 * {@code {type}}, {@code {id}}, {@code {date}} (yyyyMMdd) and {@code {time}} (HHmmss). Pure, so it is unit tested.
 */
final class NameTemplate {
    private NameTemplate() {}

    /** The file name without extension, or null when the template is blank or renders to nothing (use the default name). */
    static String render(String template, String user, String type, String id, Date now) {
        if (template == null || template.trim().isEmpty()) return null;
        String t = template.trim();
        // shortcut: ids are not unique per slide/story, so a template without {id} gets "_<id>" (no collisions); upgrade if users object.
        if (!t.contains("{id}")) t += "_{id}";
        String out = t.replace("{user}", user).replace("{type}", type).replace("{id}", id)
                .replace("{date}", new SimpleDateFormat("yyyyMMdd", Locale.US).format(now))
                .replace("{time}", new SimpleDateFormat("HHmmss", Locale.US).format(now));
        out = out.replaceAll("[\\\\/:*?\"<>|\\p{Cntrl}]", "_").replaceFirst("^\\.+", "").trim();
        if (out.length() > 120) out = out.substring(0, 120);
        return out.isEmpty() ? null : out;
    }
}
