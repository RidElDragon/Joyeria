package com.example.joyeria.model;

import com.example.joyeria.exception.JoyaException;

import java.util.Arrays;
import java.util.List;

public class Anillo extends Joya {
    public static final List<String> MATERIALES = Arrays.asList("Oro", "Plata", "Platino");

    private Boolean esDeCompromiso;
    private String material;

    public Anillo() {
    }

    public Anillo(Long id, Boolean tieneCertificado, String descripcion, Integer anioElaboracion, Double pesoGramos,
                  Boolean esDeCompromiso, String material) throws JoyaException {
        super(id, tieneCertificado, descripcion, anioElaboracion, pesoGramos);
        setEsDeCompromiso(esDeCompromiso);
        setMaterial(material);
    }

    public Boolean getEsDeCompromiso() {
        return esDeCompromiso;
    }

    public void setEsDeCompromiso(Boolean esDeCompromiso) throws JoyaException {
        if (esDeCompromiso == null) {
            throw new JoyaException("Debe indicar si el anillo es de compromiso.");
        }
        this.esDeCompromiso = esDeCompromiso;
    }

    public String getMaterial() {
        return material;
    }

    public void setMaterial(String material) throws JoyaException {
        if (material == null || material.trim().isEmpty()) {
            throw new JoyaException("Debe seleccionar un material.");
        }
        String valor = material.trim();
        if (!MATERIALES.contains(valor)) {
            throw new JoyaException("El material debe ser Oro, Plata o Platino.");
        }
        this.material = valor;
    }

    @Override
    public String getTipo() {
        return "Anillo";
    }
}
