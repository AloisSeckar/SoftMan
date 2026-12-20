module elrh.softman.desktop {
    requires elrh.softman.core;
    requires elrh.softman.db;
    requires java.prefs;
    requires javafx.base;
    requires javafx.controls;
    requires javafx.graphics;
    requires org.apache.commons.lang3;
    requires org.controlsfx.controls;
    requires org.slf4j;
    requires ch.qos.logback.classic;
    requires atlantafx.base;
    requires org.kordamp.ikonli.javafx;
    requires org.kordamp.ikonli.feather;
    requires static lombok;

    exports elrh.softman;
}
