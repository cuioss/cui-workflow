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
package de.cuioss.workflow.testdialect;

/**
 * The subject of the neutral dialect: what its atoms, actions and steps read.
 *
 * @param payment whether the order is paid
 * @param items   how many items it holds
 * @param label   what is printed on its parcel; empty when nothing is
 */
public record Order(Payment payment, int items, String label) {

    /**
     * Whether an order is paid.
     */
    public enum Payment {

        /** It is paid. */
        PAID,

        /** It is not paid. */
        OPEN,

        /** Nobody can tell. */
        UNKNOWN
    }
}
