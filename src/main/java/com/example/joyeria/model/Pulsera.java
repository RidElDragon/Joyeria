package com.example.joyeria.model;

import com.example.joyeria.exception.JoyaException;

public class Pulsera extends Joya {
    private String tipoCierre;
    private Boolean ajustable;
    private Integer cantidadEslabones;
    private Double longitudCm;

    public Pulsera(Long id, Boolean certificado, String descripcion, Integer anio, Double peso,
                   String cierre, Boolean ajustable, Integer eslabones, Double longitud) throws JoyaException {
        super(id, certificado, descripcion, anio, peso);
        setTipoCierre(cierre);
        setAjustable(ajustable);
        setCantidadEslabones(eslabones);
        setLongitudCm(longitud);
    }

    @Override
    public String getTipo() {
        return "Pulsera";
    }

    public String getTipoCierre() {
        return tipoCierre;
    }

    public void setTipoCierre(String cierre) throws JoyaException {
        if (cierre == null || cierre.trim().isEmpty() || cierre.trim().length() > 40) {
            throw new JoyaException("El tipo de cierre debe tener entre 1 y 40 caracteres.");
        }
        tipoCierre = cierre.trim();
    }

    public Boolean getAjustable() {
        return ajustable;
    }

    public void setAjustable(Boolean valor) throws JoyaException {
        if (valor == null) {
            throw new JoyaException("Indique si la pulsera es ajustable.");
        }
        ajustable = valor;
    }

    public Integer getCantidadEslabones() {
        return cantidadEslabones;
    }

    public void setCantidadEslabones(Integer cantidad) throws JoyaException {
        if (cantidad == null || cantidad < 1 || cantidad > 9999) {
            throw new JoyaException("La cantidad de eslabones debe estar entre 1 y 9999.");
        }
        cantidadEslabones = cantidad;
    }

    public Double getLongitudCm() {
        return longitudCm;
    }

    public void setLongitudCm(Double longitud) throws JoyaException {
        if (longitud == null || !Double.isFinite(longitud) || longitud <= 0 || longitud > 100) {
            throw new JoyaException("La longitud debe ser mayor a 0 y de hasta 100 cm.");
        }
        longitudCm = longitud;
    }
}
