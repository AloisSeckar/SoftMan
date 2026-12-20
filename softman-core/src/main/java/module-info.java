module elrh.softman.core {
    requires org.apache.commons.lang3;
    requires org.slf4j;
    requires static lombok;

    exports elrh.softman.logic;
    exports elrh.softman.logic.commands;
    exports elrh.softman.logic.core;
    exports elrh.softman.logic.core.data;
    exports elrh.softman.logic.core.stats;
    exports elrh.softman.logic.enums;
    exports elrh.softman.logic.events;
    exports elrh.softman.logic.interfaces;
    exports elrh.softman.logic.managers;
    exports elrh.softman.logic.strategy;
    exports elrh.softman.utils;
    exports elrh.softman.utils.factory;

    opens elrh.softman.logic.core.data to ormlite.jdbc;
    opens elrh.softman.logic.core.stats to ormlite.jdbc;
}
