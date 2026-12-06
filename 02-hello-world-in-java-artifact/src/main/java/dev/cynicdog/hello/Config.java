package dev.cynicdog.hello;

import java.io.InputStream;
import java.util.HashMap;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.yaml.snakeyaml.Yaml;

/**
 * Reads application.yaml and resolves ${VARIABLE:default} against the OS environment.
 * Frameworks do this behind the scenes; here it is 40 lines you can read.
 */
public final class Config {

    private static final Pattern PLACEHOLDER = Pattern.compile("\\$\\{(\\w+)(?::([^}]*))?}");
    private final Map<String, String> values = new HashMap<>();

    /** Loads a YAML file from the classpath; {@code env} is normally System.getenv(). */
    public Config(String resource, Map<String, String> env) {
        InputStream in = Config.class.getClassLoader().getResourceAsStream(resource);
        if (in == null) throw new IllegalArgumentException(resource + " not found");
        flatten("", new Yaml().load(in), env);
    }

    /** The value for a dotted key such as {@code hello.message}. */
    public String get(String key) {
        String value = values.get(key);
        if (value == null) throw new IllegalArgumentException("No value for '" + key + "'");
        return value;
    }

    public int getInt(String key) {
        return Integer.parseInt(get(key));
    }

    /** {hello: {message: x}} becomes {"hello.message": "x"}, with placeholders resolved. */
    @SuppressWarnings("unchecked")
    private void flatten(String prefix, Map<String, Object> node, Map<String, String> env) {
        node.forEach((name, value) -> {
            String key = prefix.isEmpty() ? name : prefix + "." + name;
            if (value instanceof Map<?, ?> child) flatten(key, (Map<String, Object>) child, env);
            else if (value != null) values.put(key, resolve(value.toString(), env));
        });
    }

    /** Replaces each ${NAME:default} with env.get(NAME), or the default when NAME is unset. */
    static String resolve(String text, Map<String, String> env) {
        Matcher m = PLACEHOLDER.matcher(text);
        StringBuilder out = new StringBuilder();
        while (m.find()) {
            String value = env.getOrDefault(m.group(1), m.group(2));
            if (value == null) throw new IllegalStateException(m.group(1) + " is not set and has no default");
            m.appendReplacement(out, Matcher.quoteReplacement(value));
        }
        return m.appendTail(out).toString();
    }
}
