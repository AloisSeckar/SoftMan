module elrh.softman.db {
    requires elrh.softman.core;
    requires java.sql;
    requires org.apache.commons.lang3;
    requires org.slf4j;
    requires ormlite.jdbc;
    requires org.xerial.sqlitejdbc;
    requires static lombok;

    exports elrh.softman.db;
    opens elrh.softman.db to ormlite.jdbc;
}
