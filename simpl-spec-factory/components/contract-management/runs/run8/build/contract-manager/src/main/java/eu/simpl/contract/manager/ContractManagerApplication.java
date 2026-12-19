package eu.simpl.contract.manager;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

/** The Contract Manager (contract-manager-be): owns the usage contract (D3). */
@SpringBootApplication(scanBasePackages = "eu.simpl.contract")
@EnableScheduling
public class ContractManagerApplication {

    public static void main(String[] args) {
        SpringApplication.run(ContractManagerApplication.class, args);
    }
}
