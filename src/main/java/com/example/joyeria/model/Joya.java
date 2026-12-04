package com.example.joyeria.model;

import com.example.joyeria.exception.JoyaException;

public abstract class Joya {
    private Long id;
    private Boolean tieneCertificado;
    private String descripcion;
    private Integer anioElaboracion;
    private Double pesoGramos;

    protected Joya() {
    }

    protected Joya(Long id, Boolean tieneCertificado, String descripcion, Integer anioElaboracion, Double pesoGramos)
            throws JoyaException {
        setId(id);
        setTieneCertificado(tieneCertificado);
        setDescripcion(descripcion);
        setAnioElaboracion(anioElaboracion);
        setPesoGramos(pesoGramos);
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) throws JoyaException {
        if (id == null || id <= 0) {
            throw new JoyaException("El ID debe ser un número entero positivo.");
        }
        this.id = id;
    }

    public Boolean getTieneCertificado() {
        return tieneCertificado;
    }

    public void setTieneCertificado(Boolean tieneCertificado) throws JoyaException {
        if (tieneCertificado == null) {
            throw new JoyaException("Debe indicar si la joya tiene certificado.");
        }
        this.tieneCertificado = tieneCertificado;
    }

    public String getDescripcion() {
        return descripcion;
    }

    public void setDescripcion(String descripcion) throws JoyaException {
        if (descripcion == null || descripcion.trim().isEmpty()) {
            throw new JoyaException("La descripción es obligatoria.");
        }
        String valor = descripcion.trim();
        if (valor.length() < 3 || valor.length() > 120) {
            throw new JoyaException("La descripción debe tener entre 3 y 120 caracteres.");
        }
        this.descripcion = valor;
    }

    public Integer getAnioElaboracion() {
        return anioElaboracion;
    }

    public void setAnioElaboracion(Integer anioElaboracion) throws JoyaException {
        if (anioElaboracion == null) {
            throw new JoyaException("El año de elaboración es obligatorio.");
        }
        int anioActual = java.time.Year.now().getValue();
        if (anioElaboracion < 1900 || anioElaboracion > anioActual) {
            throw new JoyaException("El año de elaboración debe estar entre 1900 y " + anioActual + ".");
        }
        this.anioElaboracion = anioElaboracion;
    }

    public Double getPesoGramos() {
        return pesoGramos;
    }

    public void setPesoGramos(Double pesoGramos) throws JoyaException {
        if (pesoGramos == null) {
            throw new JoyaException("El peso en gramos es obligatorio.");
        }
        if (pesoGramos <= 0 || pesoGramos > 10000) {
            throw new JoyaException("El peso en gramos debe ser mayor a 0 y menor o igual a 10000.");
        }
        this.pesoGramos = pesoGramos;
    }

    public abstract String getTipo();
}
