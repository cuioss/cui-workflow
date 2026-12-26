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
package de.cuioss.workflow.verify.internal;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * The strongly connected components of a graph: two ids are in one component when each leads to the other. An id lies
 * on a cycle when an edge leads from it into its own component. The graph is read twice, each edge once each time, and
 * without a nested call for each id on the way, so that its size is not bounded by the stack.
 */
final class Components {

    private Components() {
    }

    /** An id on the way, with the targets that are still to follow. */
    private record Open(String id, Iterator<String> targets) {
    }

    /**
     * Finds the components of a graph.
     *
     * @param edges the targets of each id; a target that is no key is left out
     * @return for each key the id that stands for its component
     */
    static Map<String, String> of(Map<String, List<String>> edges) {
        var sources = new HashMap<String, List<String>>();
        edges.forEach((from, targets) -> targets.forEach(
                target -> sources.computeIfAbsent(target, _ -> new ArrayList<>()).add(from)));
        var components = new HashMap<String, String>();
        for (var id : finished(edges).reversed()) {
            if (components.putIfAbsent(id, id) == null) {
                var next = new ArrayDeque<>(List.of(id));
                while (!next.isEmpty()) {
                    sources.getOrDefault(next.poll(), List.of()).stream()
                            .filter(source -> components.putIfAbsent(source, id) == null).forEach(next::add);
                }
            }
        }
        return components;
    }

    /** {@return the keys, each after all that it leads to but what leads back to it} */
    private static List<String> finished(Map<String, List<String>> edges) {
        var finished = new ArrayList<String>();
        var seen = new HashSet<String>();
        edges.keySet().stream().filter(seen::add).forEach(id -> follow(id, edges, seen, finished));
        return finished;
    }

    private static void follow(String from, Map<String, List<String>> edges, Set<String> seen,
            List<String> finished) {
        var way = new ArrayDeque<Open>();
        way.push(new Open(from, edges.get(from).iterator()));
        while (!way.isEmpty()) {
            var last = way.getFirst();
            if (last.targets().hasNext()) {
                var target = last.targets().next();
                if (edges.containsKey(target) && seen.add(target)) {
                    way.push(new Open(target, edges.get(target).iterator()));
                }
            } else {
                finished.add(way.pop().id());
            }
        }
    }
}
