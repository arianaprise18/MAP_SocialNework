module socialnetwork {
    requires javafx.controls;
    requires javafx.fxml;
    requires java.sql;
    requires org.postgresql.jdbc;

    opens app to javafx.graphics, javafx.fxml;
    opens controller to javafx.fxml;
    opens domain to javafx.base;

    exports app;
    exports controller;
    exports domain;
    exports dto.report;
    exports domain.validation;
    exports repository;
    exports service;
    exports util.paging;
    exports utils.events;
    exports utils.observer;
}