package eu.simpl.contract.ui;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/** The Contract UI backend (contract-ui-be). */
@SpringBootApplication(scanBasePackages = "eu.simpl.contract")
public class ContractUiApplication {
    public static void main(String[] args) {
        SpringApplication.run(ContractUiApplication.class, args);
    }
}
