package com.bookmyshow.security;
import io.jsonwebtoken.JwtException;
import jakarta.servlet.*;
import jakarta.servlet.http.*;
import org.springframework.http.HttpHeaders;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.*;
import org.springframework.security.web.authentication.WebAuthenticationDetailsSource;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;
import java.io.IOException;
@Component
public class jwtAuthenticationFilter extends OncePerRequestFilter {
    private final jwtService jwtService;
    private final UserDetailsService userDetailsService;
    public jwtAuthenticationFilter(jwtService jwtService, UserDetailsService userDetailsService) {
        this.jwtService=jwtService; this.userDetailsService=userDetailsService;
    }
    @Override protected void doFilterInternal(HttpServletRequest req, HttpServletResponse res, FilterChain chain)
            throws ServletException, IOException {
        String auth=req.getHeader(HttpHeaders.AUTHORIZATION);
        if(auth==null||!auth.startsWith("Bearer ")){chain.doFilter(req,res);return;}
        String token=auth.substring(7);
        try {
            String username=jwtService.extractUsername(token);
            if(username!=null&&SecurityContextHolder.getContext().getAuthentication()==null){
                UserDetails ud=userDetailsService.loadUserByUsername(username);
                if(ud instanceof AccountDetails account&&jwtService.isTokenValid(token,account)){
                    UsernamePasswordAuthenticationToken authToken=new UsernamePasswordAuthenticationToken(ud,null,ud.getAuthorities());
                    authToken.setDetails(new WebAuthenticationDetailsSource().buildDetails(req));
                    SecurityContextHolder.getContext().setAuthentication(authToken);
                }
            }
        } catch(JwtException|IllegalArgumentException|UsernameNotFoundException e) {
            // Expired or broken token, or a user that no longer exists — treat as not logged in,
            // so public pages and login still work and protected pages return 401
            logger.debug("Ignoring unusable login token: "+e.getMessage());
        }
        chain.doFilter(req,res);
    }
}
