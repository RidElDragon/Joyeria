package com.example.joyeria.model;

import com.example.joyeria.exception.JoyaException;

import java.util.Arrays;
import java.util.List;

public class Collar extends Joya {
    public static final List<String> LARGOS = Arrays.asList("Corto", "Medio", "Largo");

    private Boolean tieneDije;
    private String largo;

    public Collar() {
    }

    public Collar(Long id, Boolean tieneCertificado, String descripcion, Integer anioElaboracion, Double pesoGramos,
                  Boolean tieneDije, String largo) throws JoyaException {
        super(id, tieneCertificado, descripcion, anioElaboracion, pesoGramos);
        setTieneDije(tieneDije);
        setLargo(largo);
    }

    public Boolean getTieneDije() {
        return tieneDije;
    }

    public void setTieneDije(Boolean tieneDije) throws JoyaException {
        if (tieneDije == null) {
            throw new JoyaException("Debe indicar si el collar tiene dije.");
        }
        this.tieneDije = tieneDije;
    }

    public String getLargo() {
        return largo;
    }

    public void setLargo(String largo) throws JoyaException {
        if (largo == null || largo.trim().isEmpty()) {
            throw new JoyaException("Debe seleccionar el largo del collar.");
        }
        String valor = largo.trim();
        if (!LARGOS.contains(valor)) {
            throw new JoyaException("El largo debe ser Corto, Medio o Largo.");
        }
        this.largo = valor;
    }

    @Override
    public String getTipo() {
        return "Collar";
    }
}
