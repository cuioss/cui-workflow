/*
 * Copyright © 2026-present CUI-OpenSource-Software (info@cuioss.de)
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *     http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */
package de.cuioss.workflow;

import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.util.Arrays;
import java.util.Collection;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.Map;
import java.util.Set;
import java.util.regex.Pattern;
import java.util.stream.Stream;

/**
 * Whether a value can change, asked of the value itself and of everything it holds. A declared type does not tell: an
 * enum can hold a cache, and an unmodifiable list can hold modifiable ones.
 */
final class ConstantValues {

    private static final Set<Class<?>> SIMPLE_TYPES = Set.of(Boolean.class, Character.class, Byte.class, Short.class,
            Integer.class, Long.class, Float.class, Double.class, String.class, Pattern.class);

    private ConstantValues() {
    }

    static boolean isConstant(Object value) {
        return isConstant(value, Collections.newSetFromMap(new IdentityHashMap<>()));
    }

    /**
     * @param visited the values already asked, so that a cycle of values ends
     */
    private static boolean isConstant(Object value, Set<Object> visited) {
        if (value == null || SIMPLE_TYPES.contains(value.getClass()) || !visited.add(value)) {
            return true;
        }
        if (isUnmodifiableCollection(value)) {
            return elementsOf(value).allMatch(element -> isConstant(element, visited));
        }
        return isOpenToInspection(value.getClass()) && fieldsOf(value.getClass())
                .allMatch(field -> Modifier.isFinal(field.getModifiers()) && isConstant(valueOf(field, value), visited));
    }

    /**
     * The collections of {@code List.of}, {@code copyOf} and {@code Stream.toList}, and none that is only a view of a
     * modifiable one.
     */
    private static boolean isUnmodifiableCollection(Object value) {
        return value.getClass().getName().startsWith("java.util.ImmutableCollections$");
    }

    private static Stream<?> elementsOf(Object collection) {
        return collection instanceof Map<?, ?> map
                ? Stream.concat(map.keySet().stream(), map.values().stream())
                : ((Collection<?>) collection).stream();
    }

    /**
     * The types whose fields tell whether a value changes: those of the core, a lambda with what it captures, and an
     * enum. A value of any other type is taken to change.
     */
    private static boolean isOpenToInspection(Class<?> type) {
        return type.getName().startsWith("de.cuioss.workflow.") || type.isHidden() || Enum.class.isAssignableFrom(type);
    }

    private static Stream<Field> fieldsOf(Class<?> type) {
        return Stream.<Class<?>>iterate(type, each -> each != Object.class && each != Enum.class, Class::getSuperclass)
                .flatMap(each -> Arrays.stream(each.getDeclaredFields()))
                .filter(field -> !Modifier.isStatic(field.getModifiers()));
    }

    static Object valueOf(Field field, Object owner) {
        try {
            field.setAccessible(true);
            return field.get(owner);
        } catch (IllegalAccessException e) {
            throw new IllegalStateException("The value of " + field + " cannot be read", e);
        }
    }
}
