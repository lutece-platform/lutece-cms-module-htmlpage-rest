/*
 * Copyright (c) 2002-2026, City of Paris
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

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import java.lang.reflect.Field;
import java.lang.reflect.Proxy;
import java.util.HashMap;
import java.util.Map;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import fr.paris.lutece.plugins.htmlpage.business.HtmlPage;
import fr.paris.lutece.plugins.htmlpage.service.IHtmlPageService;

/**
 * Choice of the page HtmlPageRest serves, with a page service answering from a map as getHtmlPageCache does for the
 * enabled pages it finds. The JAX-RS response itself is left to the e2e bench: building one needs a JAX-RS runtime.
 */
public class HtmlPageRestTest
{
    private final Map<Integer, HtmlPage> _mapPages = new HashMap<>( );
    private HtmlPageRest _rest;

    @BeforeEach
    public void setUp( ) throws ReflectiveOperationException
    {
        _mapPages.put( 1, page( "<p>public</p>", null ) );
        _mapPages.put( 2, page( "<p>private</p>", "role_agent" ) );
        _mapPages.put( 3, page( "<p>default</p>", null ) );
        _mapPages.put( 4, page( "<p>private default</p>", "role_agent" ) );

        _rest = new HtmlPageRest( );
        Field field = HtmlPageRest.class.getDeclaredField( "_htmlPageService" );
        field.setAccessible( true );
        field.set( _rest, Proxy.newProxyInstance( IHtmlPageService.class.getClassLoader( ), new Class<?> [ ] {
            IHtmlPageService.class
        }, ( proxy, method, args ) -> {
            // only getHtmlPageCache is used by the resource
            if ( "getHtmlPageCache".equals( method.getName( ) ) )
            {
                return _mapPages.get( args [0] );
            }
            throw new UnsupportedOperationException( method.getName( ) );
        } ) );
    }

    @Test
    public void testPageIsFound( )
    {
        assertEquals( "<p>public</p>", _rest.findHtmlPage( 1, 3 ).getHtmlContent( ) );
    }

    @Test
    public void testUnknownPageFallsBackOnTheDefault( )
    {
        assertEquals( "<p>default</p>", _rest.findHtmlPage( 99, 3 ).getHtmlContent( ) );
    }

    @Test
    public void testPageWithARoleFallsBackOnTheDefault( )
    {
        assertEquals( "<p>default</p>", _rest.findHtmlPage( 2, 3 ).getHtmlContent( ) );
    }

    @Test
    public void testNoServablePageGivesNull( )
    {
        assertNull( _rest.findHtmlPage( 99, 98 ) );
        assertNull( _rest.findHtmlPage( 2, 4 ) );
    }

    private static HtmlPage page( String strContent, String strRole )
    {
        HtmlPage page = new HtmlPage( );
        page.setHtmlContent( strContent );
        page.setRole( strRole );
        return page;
    }
}
