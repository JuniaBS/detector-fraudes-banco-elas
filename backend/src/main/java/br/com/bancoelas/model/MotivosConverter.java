package br.com.bancoelas.model;

import jakarta.persistence.AttributeConverter;
import jakarta.persistence.Converter;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * Guarda a lista de motivos numa coluna de texto (um motivo por linha).
 * Evita uma segunda coleção EAGER, que o Hibernate não consegue buscar junto
 * com os motivos do AlertaFraude.
 */
@Converter
public class MotivosConverter implements AttributeConverter<List<String>, String> {

    private static final String SEPARADOR = "\n";

    @Override
    public String convertToDatabaseColumn(List<String> motivos) {
        if (motivos == null || motivos.isEmpty()) {
            return null;
        }
        return String.join(SEPARADOR, motivos);
    }

    @Override
    public List<String> convertToEntityAttribute(String texto) {
        if (texto == null || texto.isBlank()) {
            return new ArrayList<>();
        }
        return new ArrayList<>(Arrays.asList(texto.split(SEPARADOR)));
    }
}
