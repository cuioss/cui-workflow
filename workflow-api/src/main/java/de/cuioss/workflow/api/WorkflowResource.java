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
package de.cuioss.workflow.api;

import org.jspecify.annotations.Nullable;

import java.util.List;


import de.cuioss.workflow.describe.Catalogue;
import de.cuioss.workflow.describe.Structure;
import de.cuioss.workflow.describe.Validation;

import jakarta.ws.rs.Consumes;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.PathParam;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.QueryParam;
import jakarta.ws.rs.core.MediaType;

/**
 * What the shared user interface asks a server: the units, the text and the structure of one, the building blocks, and
 * whether a text is valid. A server implements it under a path prefix of its own, or serves the same paths and shapes
 * by its own means.
 *
 * <p>An implementing class inherits the annotations of the methods and their parameters, as long as its own methods have
 * none, and not the {@code @Path} of this type: Jakarta RESTful Web Services 4.0, section 3.6, does not support the
 * inheritance of the annotations of an interface. The class therefore names its path itself.
 *
 * <p>The JSON of an answer has the names of the record components, the names of the constants of an enumeration, and
 * {@code null} or nothing for a component that is marked {@code @Nullable}. How a server refuses a request, for a unit it
 * does not have or a person who may not read it, is its own usual error answer.
 *
 * <p>Every operation takes a {@code scope}: the server's word for where a unit lives and what it is checked against. The
 * interface gives it no meaning, and it is no {@linkplain de.cuioss.workflow.spi.Scope scope of a unit}. A server that
 * has only one is asked without it.
 *
 * @since 0.1.0
 */
@Path("workflows")
public interface WorkflowResource {

    /**
     * Lists the units.
     *
     * @param scope the scope of the server, or {@code null} when the request names none
     * @return the units in the groups and in the order in which the user interface shows them
     */
    @GET
    @Path("units")
    @Produces(MediaType.APPLICATION_JSON)
    List<UnitGroup> units(@QueryParam("scope") @Nullable String scope);

    /**
     * Gives the text of a unit.
     *
     * @param id    the id of the unit
     * @param scope the scope of the server, or {@code null} when the request names none
     * @return the text
     */
    @GET
    @Path("units/{id}")
    @Produces(MediaType.APPLICATION_JSON)
    UnitText unit(@PathParam("id") String id, @QueryParam("scope") @Nullable String scope);

    /**
     * Describes a unit.
     *
     * @param id    the id of the unit
     * @param scope the scope of the server, or {@code null} when the request names none
     * @return the structure of the unit, as {@link de.cuioss.workflow.describe.Structures} makes it
     */
    @GET
    @Path("units/{id}/structure")
    @Produces(MediaType.APPLICATION_JSON)
    Structure structure(@PathParam("id") String id, @QueryParam("scope") @Nullable String scope);

    /**
     * Describes what a unit text can be put together from.
     *
     * @param scope the scope of the server, or {@code null} when the request names none
     * @return the catalogue, as {@link de.cuioss.workflow.describe.Catalogues} makes it
     */
    @GET
    @Path("catalogue")
    @Produces(MediaType.APPLICATION_JSON)
    Catalogue catalogue(@QueryParam("scope") @Nullable String scope);

    /**
     * Checks a text and stores nothing. A text that is not valid is an answer like any other, and no refusal of the
     * request.
     *
     * @param request the text and what it is checked against
     * @return what the check found, as {@link de.cuioss.workflow.describe.Validations} makes it, with the stages that the
     *         server adds
     */
    @POST
    @Path("validate")
    @Produces(MediaType.APPLICATION_JSON)
    @Consumes(MediaType.APPLICATION_JSON)
    Validation validate(ValidationRequest request);
}
