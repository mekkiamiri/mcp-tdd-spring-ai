package example.club;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import example.club.domain.TicketOffice;

@Configuration(proxyBeanMethods = false)
class TicketingConfiguration {

    @Bean
    TicketOffice ticketOffice(TicketingProperties properties) {
        TicketOffice office = new TicketOffice();
        properties.purchased().forEach(office::buy);
        return office;
    }
}
