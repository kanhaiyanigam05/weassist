module egss.chatapp {
    requires javafx.controls;
    requires javafx.fxml;
    requires javafx.web;

    requires org.controlsfx.controls;
    requires com.dlsc.formsfx;
    requires net.synedra.validatorfx;
    requires org.kordamp.ikonli.javafx;
    requires org.kordamp.bootstrapfx.core;
    requires eu.hansolo.tilesfx;
    requires com.almasb.fxgl.all;
    requires java.sql;
    requires pusher.java.client;
    requires jbcrypt;
    requires pusher.http.java;
    requires org.json;
    requires javafx.base;
    requires javafx.graphics;
    requires com.zaxxer.hikari;
    requires java.prefs;
    requires java.desktop;
    requires annotations;
    requires javafx.media;
    requires mysql.connector.j;

    // Open packages to FXML for reflection
    opens egss.chatapp to javafx.fxml;
    opens egss.chatapp.layout to javafx.fxml;

    // open controller package to FXMLLoader
    opens egss.chatapp.controllers to javafx.fxml;

    // Export only if you want other modules to access public API
    exports egss.chatapp;
    exports egss.chatapp.layout;
    exports egss.chatapp.controllers;
}
