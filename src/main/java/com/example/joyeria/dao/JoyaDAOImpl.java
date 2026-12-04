package com.example.joyeria.dao;

import com.example.joyeria.db.DBConnection;
import com.example.joyeria.exception.JoyaException;
import com.example.joyeria.model.Anillo;
import com.example.joyeria.model.Collar;
import com.example.joyeria.model.Joya;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Types;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class JoyaDAOImpl implements JoyaDAO {

    private static final String SQL_INSERT =
            "INSERT INTO joya (id, tipo_joya, tiene_certificado, descripcion, anio_elaboracion, peso_gramos, " +
                    "es_de_compromiso, material, tiene_dije, largo) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?)";

    private static final String SQL_UPDATE =
            "UPDATE joya SET tipo_joya = ?, tiene_certificado = ?, descripcion = ?, anio_elaboracion = ?, " +
                    "peso_gramos = ?, es_de_compromiso = ?, material = ?, tiene_dije = ?, largo = ? WHERE id = ?";

    private static final String SQL_DELETE = "DELETE FROM joya WHERE id = ?";

    private static final String SQL_SELECT_BY_ID =
            "SELECT id, tipo_joya, tiene_certificado, descripcion, anio_elaboracion, peso_gramos, " +
                    "es_de_compromiso, material, tiene_dije, largo FROM joya WHERE id = ?";

    private static final String SQL_SELECT_ALL =
            "SELECT id, tipo_joya, tiene_certificado, descripcion, anio_elaboracion, peso_gramos, " +
                    "es_de_compromiso, material, tiene_dije, largo FROM joya ORDER BY id";

    @Override
    public void crear(Joya joya) throws JoyaException {
        validarNoNula(joya);
        if (mostrarPorId(joya.getId()).isPresent()) {
            throw new JoyaException("Ya existe una joya con el ID " + joya.getId() + ".");
        }

        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(SQL_INSERT)) {
            ps.setLong(1, joya.getId());
            ps.setString(2, joya.getTipo());
            ps.setInt(3, Boolean.TRUE.equals(joya.getTieneCertificado()) ? 1 : 0);
            ps.setString(4, joya.getDescripcion());
            ps.setInt(5, joya.getAnioElaboracion());
            ps.setDouble(6, joya.getPesoGramos());
            setCamposEspecificos(ps, joya);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new JoyaException("Error al crear la joya en la base de datos.", e);
        }
    }

    @Override
    public void actualizar(Joya joya) throws JoyaException {
        validarNoNula(joya);
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(SQL_UPDATE)) {
            ps.setString(1, joya.getTipo());
            ps.setInt(2, Boolean.TRUE.equals(joya.getTieneCertificado()) ? 1 : 0);
            ps.setString(3, joya.getDescripcion());
            ps.setInt(4, joya.getAnioElaboracion());
            ps.setDouble(5, joya.getPesoGramos());
            setCamposEspecificosUpdate(ps, joya);
            ps.setLong(10, joya.getId());

            int filas = ps.executeUpdate();
            if (filas == 0) {
                throw new JoyaException("No se encontró una joya con el ID " + joya.getId() + " para actualizar.");
            }
        } catch (SQLException e) {
            throw new JoyaException("Error al actualizar la joya en la base de datos.", e);
        }
    }

    @Override
    public void eliminarPorId(Long id) throws JoyaException {
        validarId(id);
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(SQL_DELETE)) {
            ps.setLong(1, id);
            int filas = ps.executeUpdate();
            if (filas == 0) {
                throw new JoyaException("No se encontró una joya con el ID " + id + " para eliminar.");
            }
        } catch (SQLException e) {
            throw new JoyaException("Error al eliminar la joya en la base de datos.", e);
        }
    }

    @Override
    public Optional<Joya> mostrarPorId(Long id) throws JoyaException {
        validarId(id);
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(SQL_SELECT_BY_ID)) {
            ps.setLong(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return Optional.of(mapRow(rs));
                }
                return Optional.empty();
            }
        } catch (SQLException e) {
            throw new JoyaException("Error al consultar la joya por ID.", e);
        }
    }

    @Override
    public List<Joya> listar() throws JoyaException {
        List<Joya> joyas = new ArrayList<>();
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(SQL_SELECT_ALL);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                joyas.add(mapRow(rs));
            }
            return joyas;
        } catch (SQLException e) {
            throw new JoyaException("Error al listar las joyas.", e);
        }
    }

    private void setCamposEspecificos(PreparedStatement ps, Joya joya) throws SQLException {
        if (joya instanceof Anillo) {
            Anillo anillo = (Anillo) joya;
            ps.setInt(7, Boolean.TRUE.equals(anillo.getEsDeCompromiso()) ? 1 : 0);
            ps.setString(8, anillo.getMaterial());
            ps.setNull(9, Types.NUMERIC);
            ps.setNull(10, Types.VARCHAR);
        } else if (joya instanceof Collar) {
            Collar collar = (Collar) joya;
            ps.setNull(7, Types.NUMERIC);
            ps.setNull(8, Types.VARCHAR);
            ps.setInt(9, Boolean.TRUE.equals(collar.getTieneDije()) ? 1 : 0);
            ps.setString(10, collar.getLargo());
        } else {
            throw new SQLException("Tipo de joya no soportado.");
        }
    }

    private void setCamposEspecificosUpdate(PreparedStatement ps, Joya joya) throws SQLException {
        // order for update: ..., es_de_compromiso=?, material=?, tiene_dije=?, largo=? WHERE id=?
        if (joya instanceof Anillo) {
            Anillo anillo = (Anillo) joya;
            ps.setInt(6, Boolean.TRUE.equals(anillo.getEsDeCompromiso()) ? 1 : 0);
            ps.setString(7, anillo.getMaterial());
            ps.setNull(8, Types.NUMERIC);
            ps.setNull(9, Types.VARCHAR);
        } else if (joya instanceof Collar) {
            Collar collar = (Collar) joya;
            ps.setNull(6, Types.NUMERIC);
            ps.setNull(7, Types.VARCHAR);
            ps.setInt(8, Boolean.TRUE.equals(collar.getTieneDije()) ? 1 : 0);
            ps.setString(9, collar.getLargo());
        } else {
            throw new SQLException("Tipo de joya no soportado.");
        }
    }

    private Joya mapRow(ResultSet rs) throws SQLException, JoyaException {
        String tipo = rs.getString("tipo_joya");
        Long id = rs.getLong("id");
        Boolean tieneCertificado = rs.getInt("tiene_certificado") == 1;
        String descripcion = rs.getString("descripcion");
        Integer anioElaboracion = rs.getInt("anio_elaboracion");
        Double pesoGramos = rs.getDouble("peso_gramos");

        if ("Anillo".equalsIgnoreCase(tipo)) {
            Boolean esDeCompromiso = rs.getObject("es_de_compromiso") != null && rs.getInt("es_de_compromiso") == 1;
            String material = rs.getString("material");
            return new Anillo(id, tieneCertificado, descripcion, anioElaboracion, pesoGramos, esDeCompromiso, material);
        }
        if ("Collar".equalsIgnoreCase(tipo)) {
            Boolean tieneDije = rs.getObject("tiene_dije") != null && rs.getInt("tiene_dije") == 1;
            String largo = rs.getString("largo");
            return new Collar(id, tieneCertificado, descripcion, anioElaboracion, pesoGramos, tieneDije, largo);
        }
        throw new JoyaException("Tipo de joya desconocido en la base de datos: " + tipo);
    }

    private void validarNoNula(Joya joya) throws JoyaException {
        if (joya == null) {
            throw new JoyaException("La joya no puede ser nula.");
        }
        if (joya.getId() == null || joya.getId() <= 0) {
            throw new JoyaException("El ID de la joya es inválido.");
        }
    }

    private void validarId(Long id) throws JoyaException {
        if (id == null || id <= 0) {
            throw new JoyaException("Debe indicar un ID válido (entero positivo).");
        }
    }
}
