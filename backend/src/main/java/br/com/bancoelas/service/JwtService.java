package br.com.bancoelas.service;

import br.com.bancoelas.model.Usuario;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.io.Decoders;
import io.jsonwebtoken.security.Keys;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.util.Date;

/**
 * Gera e valida os tokens JWT. O segredo vem de JWT_SECRET (nunca do código):
 * pode ser um texto com 32+ caracteres ou um valor em Base64 com 32+ bytes.
 */
@Service
public class JwtService {

    private static final int TAMANHO_MINIMO = 32;

    private final SecretKey chave;
    private final long expiracaoMinutos;

    public JwtService(@Value("${app.jwt.segredo}") String segredo,
                      @Value("${app.jwt.expiracao-minutos:120}") long expiracaoMinutos) {
        this.chave = Keys.hmacShaKeyFor(bytesDoSegredo(segredo));
        this.expiracaoMinutos = expiracaoMinutos;
    }

    static byte[] bytesDoSegredo(String segredo) {
        if (segredo == null || segredo.isBlank()) {
            throw new IllegalStateException("Defina a variável de ambiente JWT_SECRET (32+ caracteres). Veja o .env.example.");
        }
        try {
            byte[] decodificado = Decoders.BASE64.decode(segredo);
            if (decodificado.length >= TAMANHO_MINIMO) {
                return decodificado;
            }
        } catch (RuntimeException naoEhBase64) {
            // segue como texto puro
        }
        byte[] texto = segredo.getBytes(StandardCharsets.UTF_8);
        if (texto.length < TAMANHO_MINIMO) {
            throw new IllegalStateException("JWT_SECRET precisa ter pelo menos " + TAMANHO_MINIMO + " caracteres.");
        }
        return texto;
    }

    public String gerarToken(Usuario usuario) {
        Date agora = new Date();
        Date expiracao = new Date(agora.getTime() + expiracaoMinutos * 60 * 1000);

        return Jwts.builder()
                .subject(usuario.getEmail())
                .claim("perfil", usuario.getPerfil().name())
                .issuedAt(agora)
                .expiration(expiracao)
                .signWith(chave)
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
                .verifyWith(chave)
                .build()
                .parseSignedClaims(token)
                .getPayload();
    }
}
