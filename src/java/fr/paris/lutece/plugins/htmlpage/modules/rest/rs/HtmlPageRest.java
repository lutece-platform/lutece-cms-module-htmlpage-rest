/*
 * Copyright (c) 2002-2023, City of Paris
 * All rights reserved.
 *
 * Redistribution and use in source and binary forms, with or without
 * modification, are permitted provided that the following conditions
 * are met:
 *
 *  1. Redistributions of source code must retain the above copyright notice
 *     and the following disclaimer.
 *
 *  2. Redistributions in binary form must reproduce the above copyright notice
 *     and the following disclaimer in the documentation and/or other materials
 *     provided with the distribution.
 *
 *  3. Neither the name of 'Mairie de Paris' nor 'Lutece' nor the names of its
 *     contributors may be used to endorse or promote products derived from
 *     this software without specific prior written permission.
 *
 * THIS SOFTWARE IS PROVIDED BY THE COPYRIGHT HOLDERS AND CONTRIBUTORS "AS IS"
 * AND ANY EXPRESS OR IMPLIED WARRANTIES, INCLUDING, BUT NOT LIMITED TO, THE
 * IMPLIED WARRANTIES OF MERCHANTABILITY AND FITNESS FOR A PARTICULAR PURPOSE
 * ARE DISCLAIMED. IN NO EVENT SHALL THE COPYRIGHT HOLDERS OR CONTRIBUTORS BE
 * LIABLE FOR ANY DIRECT, INDIRECT, INCIDENTAL, SPECIAL, EXEMPLARY, OR
 * CONSEQUENTIAL DAMAGES (INCLUDING, BUT NOT LIMITED TO, PROCUREMENT OF
 * SUBSTITUTE GOODS OR SERVICES; LOSS OF USE, DATA, OR PROFITS; OR BUSINESS
 * INTERRUPTION) HOWEVER CAUSED AND ON ANY THEORY OF LIABILITY, WHETHER IN
 * CONTRACT, STRICT LIABILITY, OR TORT (INCLUDING NEGLIGENCE OR OTHERWISE)
 * ARISING IN ANY WAY OUT OF THE USE OF THIS SOFTWARE, EVEN IF ADVISED OF THE
 * POSSIBILITY OF SUCH DAMAGE.
 *
 * License 1.0
 */

package fr.paris.lutece.plugins.htmlpage.modules.rest.rs;

import fr.paris.lutece.plugins.htmlpage.business.HtmlPage;
import fr.paris.lutece.plugins.htmlpage.modules.rest.util.AllowCorsOriginUtil;
import fr.paris.lutece.plugins.htmlpage.service.IHtmlPageService;
import fr.paris.lutece.plugins.htmlpage.utils.HtmlPageUtil;
import fr.paris.lutece.plugins.rest.service.RestConstants;
import fr.paris.lutece.util.json.ErrorJsonResponse;
import fr.paris.lutece.util.json.JsonResponse;
import fr.paris.lutece.util.json.JsonUtil;
import fr.paris.lutece.portal.service.util.AppLogService;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.PathParam;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.QueryParam;
import jakarta.ws.rs.core.Context;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import jakarta.ws.rs.core.Response.ResponseBuilder;

/**
 * HtmlPageRest
 */
@Path( RestConstants.BASE_PATH + Constants.API_PATH + Constants.VERSION_PATH + Constants.HTMLPAGE_PATH )
@ApplicationScoped
public class HtmlPageRest
{
    private static final int VERSION_1 = 1;

    @Inject
    private IHtmlPageService _htmlPageService;

    /**
     * Get HtmlPage
     * 
     * @param request
     *            the HTTP request, read for the CORS origin
     * @param nVersion
     *            the API version
     * @param id
     *            the id
     * @param idDefault
     *            the idDefault
     * @return the HtmlPage
     */
    @GET
    @Path( Constants.ID_PATH )
    @Produces( MediaType.APPLICATION_JSON )
    public Response getHtmlPage( @Context HttpServletRequest request, @PathParam( Constants.VERSION ) Integer nVersion, @PathParam( Constants.ID ) int id, @QueryParam( Constants.ID_DEFAULT ) int idDefault )
    {
        ResponseBuilder responseBuilder = Response.ok();
        if ( nVersion == VERSION_1 )
        {            
            AllowCorsOriginUtil.setResponse( responseBuilder, request );         
            return getHtmlPageV1( responseBuilder, id, idDefault );
        }
        // A consumer calling an unknown version is answered 404, it is no error of the server
        AppLogService.debug( "{} : version {}", Constants.ERROR_NOT_FOUND_VERSION, nVersion );
        return responseBuilder.status( Response.Status.NOT_FOUND ).entity( JsonUtil.buildJsonResponse( new ErrorJsonResponse( Response.Status.NOT_FOUND.name( ), Constants.ERROR_NOT_FOUND_VERSION ) ) )
                .build( );
    }

    /**
     * Get HtmlPage V1
     * 
     * @param responseBuilder
     *            the response builder, CORS headers already set
     * @param id
     *            the id
     * @param idDefault
     *            the idDefault
     * @return the HtmlPage for the version 1
     */
    private Response getHtmlPageV1( ResponseBuilder responseBuilder, int id, int idDefault )
    {
        HtmlPage htmlPage = findHtmlPage( id, idDefault );

        if ( htmlPage == null )
        {
            // A consumer asking for a page that cannot be served is answered 404, it is no error of the server
            AppLogService.debug( "{} : id {}, id_default {}", Constants.ERROR_NOT_FOUND_RESOURCE, id, idDefault );
            return responseBuilder.status( Response.Status.NOT_FOUND ).entity( JsonUtil.buildJsonResponse( new ErrorJsonResponse( Response.Status.NOT_FOUND.name( ), Constants.ERROR_NOT_FOUND_RESOURCE ) ) )
                    .build( );
        }

        return responseBuilder.status( Response.Status.OK ).entity( JsonUtil.buildJsonResponse( new JsonResponse( htmlPage.getHtmlContent( ) ) ) ).build( );
    }

    /**
     * Finds the page to serve: the page of the given id, else the default page, provided it is enabled and restricted to
     * no role.
     * 
     * @param id
     *            the id
     * @param idDefault
     *            the idDefault
     * @return the page to serve, or null when neither page can be served
     */
    HtmlPage findHtmlPage( int id, int idDefault )
    {
        HtmlPage htmlPage = _htmlPageService.getHtmlPageCache( id );

        if ( htmlPage == null || HtmlPageUtil.isRoleExist( htmlPage.getRole( ) ) )
        {
            htmlPage = _htmlPageService.getHtmlPageCache( idDefault );
        }

        if ( htmlPage == null || HtmlPageUtil.isRoleExist( htmlPage.getRole( ) ) )
        {
            return null;
        }

        return htmlPage;
    }

}
