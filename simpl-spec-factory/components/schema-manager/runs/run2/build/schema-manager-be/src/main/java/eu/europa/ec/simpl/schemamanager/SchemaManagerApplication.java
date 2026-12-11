package eu.europa.ec.simpl.schemamanager;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/** Entry point of the Schema Manager backend. */
@SpringBootApplication
public class SchemaManagerApplication {

    /**
     * @param args command line arguments
     */
    public static void main(String[] args) {
        SpringApplication.run(SchemaManagerApplication.class, args);
    }
}
