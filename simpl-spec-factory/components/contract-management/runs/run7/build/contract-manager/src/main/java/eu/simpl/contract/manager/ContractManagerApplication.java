package eu.simpl.contract.manager;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/** The Contract Manager (contract-manager-be). */
@SpringBootApplication(scanBasePackages = "eu.simpl.contract")
public class ContractManagerApplication {
    public static void main(String[] args) {
        SpringApplication.run(ContractManagerApplication.class, args);
    }
}
