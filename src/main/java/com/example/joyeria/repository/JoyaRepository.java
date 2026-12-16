package com.example.joyeria.repository;

import com.example.joyeria.exception.JoyaException;
import com.example.joyeria.model.Joya;

import java.util.List;
import java.util.Optional;

public interface JoyaRepository {
    void crear(Joya joya) throws JoyaException;

    void actualizar(Joya joya) throws JoyaException;

    void eliminarPorId(Long id) throws JoyaException;

    Optional<Joya> mostrarPorId(Long id) throws JoyaException;

    List<Joya> listar() throws JoyaException;

    String verificarInicializacion() throws JoyaException;

    void inicializar() throws JoyaException;
}
