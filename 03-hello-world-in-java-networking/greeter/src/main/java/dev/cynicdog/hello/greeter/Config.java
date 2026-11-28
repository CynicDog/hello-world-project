package dev.cynicdog.hello.greeter;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.util.HashMap;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.yaml.snakeyaml.Yaml;

/**
 * Reads application.yaml and resolves ${VARIABLE:default} placeholders against the
 * OS environment. Frameworks do this for you behind the scenes; here it is 60 lines,
 * so you can see exactly where the message comes from.
 *
 * <pre>
 *   hello:
 *     message: ${HELLO_MESSAGE:fallback}   ->   get("hello.message")
 * </pre>
 */
public final class Config {

    private static final Pattern PLACEHOLDER = Pattern.compile("\\$\\{([A-Za-z_][A-Za-z0-9_]*)(?::([^}]*))?}");

    private final Map<String, String> values;

    private Config(Map<String, String> values) {
        this.values = values;
    }

    /** Loads a YAML file from the classpath and resolves placeholders with the given environment. */
    public static Config load(String resource, Map<String, String> env) {
        try (InputStream in = Config.class.getClassLoader().getResourceAsStream(resource)) {
            if (in == null) {
                throw new IllegalArgumentException(resource + " not found on the classpath");
            }
            Map<String, Object> tree = new Yaml().load(in);
            Map<String, String> flat = new HashMap<>();
            flatten("", tree, flat, env);
            return new Config(flat);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    /** The value for a dotted key such as {@code hello.message}; fails loudly if it is missing. */
    public String get(String key) {
        String value = values.get(key);
        if (value == null) {
            throw new IllegalArgumentException("No configuration value for '" + key + "'");
        }
        return value;
    }

    public int getInt(String key) {
        return Integer.parseInt(get(key));
    }

    /** Turns {@code {hello: {message: x}}} into {@code {"hello.message": "x"}}, resolving placeholders. */
    private static void flatten(String prefix, Map<String, Object> node, Map<String, String> out, Map<String, String> env) {
        for (Map.Entry<String, Object> entry : node.entrySet()) {
            String key = prefix.isEmpty() ? entry.getKey() : prefix + "." + entry.getKey();
            Object value = entry.getValue();
            if (value instanceof Map<?, ?> child) {
                @SuppressWarnings("unchecked")
                Map<String, Object> childMap = (Map<String, Object>) child;
                flatten(key, childMap, out, env);
            } else if (value != null) {
                out.put(key, resolve(String.valueOf(value), env));
            }
        }
    }

    /** Replaces every ${NAME:default} in {@code raw} with env.get(NAME), or the default when unset. */
    static String resolve(String raw, Map<String, String> env) {
        Matcher m = PLACEHOLDER.matcher(raw);
        StringBuilder sb = new StringBuilder();
        while (m.find()) {
            String name = m.group(1);
            String fallback = m.group(2);
            String replacement = env.get(name);
            if (replacement == null) {
                if (fallback == null) {
                    throw new IllegalStateException("Environment variable " + name + " is not set and has no default");
                }
                replacement = fallback;
            }
            m.appendReplacement(sb, Matcher.quoteReplacement(replacement));
        }
        m.appendTail(sb);
        return sb.toString();
    }
}
