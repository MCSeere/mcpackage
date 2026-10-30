package io.github.mcseere.mcpackage.tools;

import java.lang.reflect.Method;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Reads a {@link ToolCaller} off MCAgents' {@code AIAccount} record by
 * reflection, so no MCAgents type is ever imported.
 */
final class AccountReader {

    /**
     * Account accessors resolved per record class, so each is looked up once.
     */
    private static final Map<Class<?>, Map<String, Method>> ACCESSORS = new ConcurrentHashMap<>();

    /**
     * Prevents instantiation: this class is a holder of static readers.
     */
    private AccountReader() {
    }

    /**
     * Reads the caller off MCAgents' {@code AIAccount} record.
     *
     * @param account The account record; may be null.
     * @return The caller, with null fields when the record could not be read.
     */
    static ToolCaller toCaller(Object account) {
        if (account == null) {
            return new ToolCaller(null, null);
        }
        return new ToolCaller(readString(account, "accountType"), readString(account, "accountUuid"));
    }

    /**
     * Reads a no-argument accessor as text, caching the lookup per class.
     *
     * @param target The object to read from.
     * @param name   The accessor name.
     * @return The value as a string, or null when it is absent or failed.
     */
    private static String readString(Object target, String name) {
        Method accessor = ACCESSORS
                .computeIfAbsent(target.getClass(), type -> new ConcurrentHashMap<>())
                .computeIfAbsent(name, key -> findAccessor(target.getClass(), key));
        if (accessor == null) {
            return null;
        }
        try {
            Object value = accessor.invoke(target);
            return (value == null) ? null : value.toString();
        } catch (ReflectiveOperationException | RuntimeException e) {
            return null;
        }
    }

    /**
     * Looks a public no-argument method up, returning null instead of throwing.
     *
     * @param type The class to search.
     * @param name The method name.
     * @return The method, or null when the class does not declare it.
     */
    private static Method findAccessor(Class<?> type, String name) {
        try {
            return type.getMethod(name);
        } catch (NoSuchMethodException e) {
            return null;
        }
    }
}
