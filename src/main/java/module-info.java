module com.example.joyeria {
    requires javafx.controls;
    requires javafx.fxml;
    requires java.sql;
    requires java.xml;
    requires com.google.gson;
    requires com.oracle.database.jdbc;
    requires com.sun.jna.platform;

    requires org.controlsfx.controls;
    requires org.kordamp.bootstrapfx.core;

    opens com.example.joyeria to javafx.fxml;
    opens com.example.joyeria.controller to javafx.fxml;
    opens com.example.joyeria.model to javafx.base;

    exports com.example.joyeria;
}
