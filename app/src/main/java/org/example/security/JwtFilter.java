package org.example.security;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.example.service.CustomUserDetailsService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.security.web.authentication.WebAuthenticationDetailsSource;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
/*
 * OncePerRequestFilter: Bu sınıf, her HTTP isteği için bir kez çalıştırılan filtreler oluşturmak için kullanılır.
 * Bu, özellikle kimlik doğrulama ve yetkilendirme işlemleri için faydalıdır çünkü her isteğin güvenlik bağlamını doğru şekilde ayarlamak önemlidir.
 * Eğer bir filtre, her istek için birden fazla kez çalıştırılırsa, bu durum güvenlik açıklarına veya beklenmeyen davranışlara yol açabilir.
 * OncePerRequestFilter, bu tür sorunları önler ve filtrelerin her istek için yalnızca bir kez çalışmasını garanti eder.
 * Bu, uygulamanızın güvenliğini artırır ve filtrelerin doğru şekilde çalışmasını sağlar.
 * Yani bu sınıfı extend ettiğimizde, yazdığımız filtre her istek için sadece bir kez çalışır.
 * Bu, özellikle kimlik doğrulama ve yetkilendirme işlemleri için önemlidir çünkü bu işlemler genellikle her istek için yalnızca bir kez yapılmalıdır.
 * Eğer bir filtre, her istek için birden fazla kez çalıştırılırsa, bu durum güvenlik açıklarına veya beklenmeyen davranışlara yol açabilir.
 * OncePerRequestFilter, bu tür sorunları önler ve filtrelerin her istek için yalnızca bir kez çalışmasını garanti eder.
 * Bu, uygulamanızın güvenliğini artırır ve filtrelerin doğru şekilde çalışmasını sağlar.
 */
@Component
public class JwtFilter extends OncePerRequestFilter {

    @Autowired
    private JwtUtil jwtUtil;

    @Autowired
    private CustomUserDetailsService userDetailsService;

    private String mySecretKey = "thisismysecretkeyanditshouldbeverylonganditshouldnotbehardcoded"; // Bu keyi daha güvenli bir şekilde saklamalısınız, örneğin environment variable olarak


    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response,
                                    FilterChain filterChain) throws ServletException, IOException {
        System.out.println("JWT Filter ÇALIŞIYOR path=" + request.getServletPath());
        //Login ve Register endpointlerini filtreleme, yani bu endpointlere gelen isteklerde token kontrolü yapmıyoruz
        String path = request.getServletPath();
        if (path.equals("/auth/login") || path.equals("/auth/register")) {
            filterChain.doFilter(request, response);
            return;
        }
        //önce null olarak token ve username değişkenlerini atıyoruz
        String token = null;
        String username = null;
        //1. önce request'in authorization headerini alıyoruz
        String authHeader = request.getHeader("Authorization");
        //2. eğer authorization headeri boş ise veya Bearer ile başlamıyorsa
        if(authHeader != null && authHeader.startsWith("Bearer ")){
            //2.1 tokenin Bearer'i atılmış kısmı olan yer olduğunu bildiğimizden önce Bearer'i atıyoruz sonra tokeni alıyoruz
            token = authHeader.substring(7);
            //2.2 tokeni kullanarak username'yi alıyoruz
            username = jwtUtil.extractUsername(token);
        }
        //3. eğer username boş değilse ve authenticate olmamış ise user
        if(username != null && SecurityContextHolder.getContext().getAuthentication() == null){
            org.springframework.security.core.userdetails.UserDetails userDetails = null;
            String role = null;
            try {
                io.jsonwebtoken.Claims claims = io.jsonwebtoken.Jwts.parser()
                        .setSigningKey(mySecretKey)
                        .parseClaimsJws(token)
                        .getBody();
                role = claims.get("role", String.class);
            } catch (Exception e) {
                // Token bozuksa veya expire olduysa, DB'den user çekmeye çalışacağız
            }
            if(role != null) {
                userDetails = org.springframework.security.core.userdetails.User
                        .withUsername(username)
                        .password("") // Şifreyi burada kullanmıyoruz
                        .authorities(role)
                        .build();
            } else {
                // Geri uyumluluk için DB'den çek
                userDetails = userDetailsService.loadUserByUsername(username);
            }
            System.out.println("JwtFilter username: " + username);
            System.out.println("JwtFilter role: " + role);
            System.out.println("JwtFilter userDetails: " + userDetails);
            System.out.println("JwtFilter authorities: " + userDetails.getAuthorities());
            System.out.println("JwtFilter validateToken: " + jwtUtil.validateToken(token, userDetails));
            System.out.println("JwtFilter context: " + SecurityContextHolder.getContext().getAuthentication());
            //3.2 tokeni username ile valide ediyoruz ve eğer doğru ise bu bu tokeni securitycontextholder'daki token yapıyoruz
            if(jwtUtil.validateToken(token, userDetails)){
                UsernamePasswordAuthenticationToken authToken  = new UsernamePasswordAuthenticationToken(
                        userDetails, null, userDetails.getAuthorities()
                );
                authToken.setDetails(new org.springframework.security.web.authentication.WebAuthenticationDetailsSource().buildDetails(request));
                SecurityContextHolder.getContext().setAuthentication(authToken);
            }
        }
        //4. her bir requestte bu zincir devam etsin istiyoruz
        filterChain.doFilter(request, response);
    }
}