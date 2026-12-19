package eu.simpl.contract.ui;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/** Contract UI backend (contract-ui-be): offer presentation and offer timeout (D3). */
@SpringBootApplication(scanBasePackages = "eu.simpl.contract")
public class ContractUiApplication {

    public static void main(String[] args) {
        SpringApplication.run(ContractUiApplication.class, args);
    }
}
