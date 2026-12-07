package com.poketeambuilder.utils.search;

import java.util.Collection;

import java.lang.reflect.Field;
import java.lang.reflect.Modifier;

import org.springframework.util.ReflectionUtils;

/**
 * Tells a search by name alone apart from a filtered one. A filtered search (type, generation,
 * learnable by...) that comes back empty says nothing about the name, so only a name-only search
 * counts as a missed search.
 *
 * <p>Reads the filter's fields rather than a hand-kept list, so a criterion added to a filter
 * DTO later is taken into account without anyone updating this.</p>
 */
public final class NameOnlySearch {

    private static final String NAME_FIELD = "name";

    private NameOnlySearch() {
    }

    /**
     * The filter's {@code name} when it is the only criterion set, otherwise {@code null}. Blank
     * strings and empty collections count as unset.
     */
    public static String termOf(Object filter) {
        if (filter == null) {
            return null;
        }
        String name = null;
        for (Class<?> type = filter.getClass(); type != null && type != Object.class; type = type.getSuperclass()) {
            for (Field field : type.getDeclaredFields()) {
                if (Modifier.isStatic(field.getModifiers())) {
                    continue;
                }
                ReflectionUtils.makeAccessible(field);
                Object value = ReflectionUtils.getField(field, filter);
                if (NAME_FIELD.equals(field.getName())) {
                    name = isSet(value) ? (String) value : null;
                } else if (isSet(value)) {
                    return null;
                }
            }
        }
        return name;
    }

    private static boolean isSet(Object value) {
        if (value == null) {
            return false;
        }
        if (value instanceof String text) {
            return !text.isBlank();
        }
        if (value instanceof Collection<?> values) {
            return !values.isEmpty();
        }
        return true;
    }
}
