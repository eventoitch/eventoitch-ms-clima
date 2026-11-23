package mx.edu.itch.eventoitch.clima;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cloud.openfeign.EnableFeignClients;

@SpringBootApplication
@EnableFeignClients
public class MsClimaApplication {

    public static void main(String[] args) {
        SpringApplication.run(MsClimaApplication.class, args);
    }
}
