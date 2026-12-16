package com.example.joyeria.repository;

import com.example.joyeria.dao.JoyaDAO;
import com.example.joyeria.dao.JoyaDAOImpl;
import com.example.joyeria.db.DBConnection;
import com.example.joyeria.exception.JoyaException;
import com.example.joyeria.model.Joya;

import java.util.List;
import java.util.Optional;

public class JoyaRepositoryImpl implements JoyaRepository {
    private final JoyaDAO joyaDAO;

    public JoyaRepositoryImpl() {
        this.joyaDAO = new JoyaDAOImpl();
    }

    public JoyaRepositoryImpl(JoyaDAO joyaDAO) {
        this.joyaDAO = joyaDAO;
    }

    public static JoyaRepositoryImpl paraConexion(DBConnection conexion) {
        return new JoyaRepositoryImpl(new JoyaDAOImpl(conexion));
    }

    @Override
    public void crear(Joya joya) throws JoyaException {
        joyaDAO.crear(joya);
    }

    @Override
    public void actualizar(Joya joya) throws JoyaException {
        joyaDAO.actualizar(joya);
    }

    @Override
    public void eliminarPorId(Long id) throws JoyaException {
        joyaDAO.eliminarPorId(id);
    }

    @Override
    public Optional<Joya> mostrarPorId(Long id) throws JoyaException {
        return joyaDAO.mostrarPorId(id);
    }

    @Override
    public List<Joya> listar() throws JoyaException {
        return joyaDAO.listar();
    }

    @Override
    public String verificarInicializacion() throws JoyaException {
        return joyaDAO.verificarInicializacion();
    }

    @Override
    public void inicializar() throws JoyaException {
        joyaDAO.inicializar();
    }
}
