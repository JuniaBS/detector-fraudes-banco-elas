
package br.com.bancoelas.service;

import br.com.bancoelas.model.Usuario;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.io.Decoders;
import io.jsonwebtoken.security.Keys;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import javax.crypto.SecretKey;
import java.util.Date;

@Service
public class JwtService {

    @Value("${app.jwt.segredo}")
    private String segredo;

    @Value("${app.jwt.expiracao-minutos:120}")
    private long expiracaoMinutos;

    private SecretKey getChave() {
        byte[] chaveDecodificada = Decoders.BASE64.decode(segredo);
        return Keys.hmacShaKeyFor(chaveDecodificada);
    }

    public String gerarToken(Usuario usuario) {

        Date agora = new Date();
        Date expiracao = new Date(
            agora.getTime() + expiracaoMinutos * 60 * 1000
        );

        return Jwts.builder()
            .subject(usuario.getEmail())
            .claim("perfil", usuario.getPerfil().name())
            .issuedAt(agora)
            .expiration(expiracao)
            .signWith(getChave())
            .compact();
    }

    public String extrairEmail(String token) {
        return extrairClaims(token).getSubject();
    }

    public String extrairPerfil(String token) {
        return extrairClaims(token).get("perfil", String.class);
    }
    
    public boolean validarToken(String token) {
        try {
            extrairClaims(token);
            return true;
        } catch (Exception e) {
            return false;
        }
    }

    private Claims extrairClaims(String token) {
        return Jwts.parser()
            .verifyWith(getChave())
            .build()
            .parseSignedClaims(token)
            .getPayload();
    }
}
