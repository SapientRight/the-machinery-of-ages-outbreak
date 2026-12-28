package dev.tmoa.outbreak;

import com.electronwill.nightconfig.core.UnmodifiableConfig;
import net.neoforged.neoforge.common.ModConfigSpec;
import net.neoforged.neoforge.common.ModConfigSpec.ValueSpec;

import java.util.ArrayList;
import java.util.List;

/**
 * Prints every setting for check.py, one per line: file, path, default, range, translation key and comment, with tabs in
 * between. Sections have no default. The class with the two specs is an argument, so that it can also read older versions.
 */
public final class SettingsList {
    public static void main(String[] args) throws Exception {
        Class<?> config = Class.forName(args[0]);
        for (String file : new String[]{"COMMON", "CLIENT"}) {
            ModConfigSpec spec = (ModConfigSpec) config.getField(file + "_SPEC").get(null);
            list(file, spec, spec.getSpec(), new ArrayList<>());
        }
    }

    private static void list(String file, ModConfigSpec spec, UnmodifiableConfig section, List<String> path) {
        for (UnmodifiableConfig.Entry entry : section.entrySet()) {
            path.add(entry.getKey());
            if (entry.getValue() instanceof ValueSpec value) {
                print(file, path, value.getDefault(), value.getRange(), value.getTranslationKey(), value.getComment());
            } else {
                print(file, path, "", "", spec.getLevelTranslationKey(path), spec.getLevelComment(path));
                list(file, spec, entry.getValue(), path);
            }
            path.removeLast();
        }
    }

    private static void print(String file, List<String> path, Object... values) {
        StringBuilder line = new StringBuilder(file + '\t' + String.join(".", path));
        for (Object value : values) {
            line.append('\t').append(value == null ? "" : value.toString().replaceAll("\\s+", " "));
        }
        System.out.println(line);
    }
}