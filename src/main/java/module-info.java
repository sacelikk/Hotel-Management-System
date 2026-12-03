module org.apache.maven.archetypes.hotelflow {
    requires javafx.controls;
    requires javafx.fxml;
    requires java.sql;
    requires java.naming;
    requires org.apache.logging.log4j;
    requires org.hibernate.orm.core;
    requires jakarta.persistence;

    opens org.apache.maven.archetypes.hotelflow to javafx.fxml;
    exports org.apache.maven.archetypes.hotelflow;
    exports org.apache.maven.archetypes.hotelflow.Controller;
    exports org.apache.maven.archetypes.hotelflow.Model;
    exports org.apache.maven.archetypes.hotelflow.Util;
    exports org.apache.maven.archetypes.hotelflow.Service;
    exports org.apache.maven.archetypes.hotelflow.dao;

    opens org.apache.maven.archetypes.hotelflow.Model to javafx.base, javafx.fxml, org.hibernate.orm.core;
    opens org.apache.maven.archetypes.hotelflow.Controller to javafx.fxml;
    opens org.apache.maven.archetypes.hotelflow.Util to javafx.base;
    opens org.apache.maven.archetypes.hotelflow.Service to javafx.base;
    opens org.apache.maven.archetypes.hotelflow.dao to org.hibernate.orm.core;
}
