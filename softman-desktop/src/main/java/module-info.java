module elrh.softman.desktop {
    requires transitive elrh.softman.core;
    requires elrh.softman.db;
    requires transitive java.prefs;
    requires javafx.base;
    requires javafx.controls;
    requires transitive javafx.graphics;
    requires org.apache.commons.lang3;
    requires org.controlsfx.controls;
    requires org.slf4j;
    requires ch.qos.logback.classic;
    requires atlantafx.base;
    requires org.kordamp.ikonli.javafx;
    requires org.kordamp.ikonli.feather;
    requires static lombok;

    exports elrh.softman;
    exports elrh.softman.gui.sim;
}
