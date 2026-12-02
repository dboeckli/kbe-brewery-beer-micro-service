package ch.dboeckli.springframeworkguru.kbe.beer.services.services.brewing;

import ch.dboeckli.springframeworkguru.kbe.beer.services.domain.Beer;
import ch.dboeckli.springframeworkguru.kbe.beer.services.repositories.BeerRepository;
import ch.dboeckli.springframeworkguru.kbe.beer.services.services.inventory.BeerInventoryService;
import ch.dboeckli.springframeworkguru.kbe.beer.services.web.mappers.BeerMapper;
import ch.guru.springframework.kbe.lib.events.BrewBeerEvent;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;
import org.springframework.jms.core.JmsTemplate;

import java.util.List;
import java.util.UUID;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.then;
import static org.mockito.Mockito.never;

class BrewingServiceImplTest {

    private static final String BREWING_REQUEST_QUEUE = "brewing.request";

    private BeerInventoryService beerInventoryService;

    private BeerRepository beerRepository;

    private JmsTemplate jmsTemplate;

    private BeerMapper beerMapper;

    private BrewingServiceImpl brewingService;

    @BeforeEach
    void setUp() {
        beerInventoryService = Mockito.mock(BeerInventoryService.class);
        beerRepository = Mockito.mock(BeerRepository.class);
        jmsTemplate = Mockito.mock(JmsTemplate.class);
        beerMapper = Mockito.mock(BeerMapper.class);

        brewingService = new BrewingServiceImpl(beerInventoryService, beerRepository, jmsTemplate, beerMapper);
        brewingService.brewingRequestQueue = BREWING_REQUEST_QUEUE;
    }

    @Test
    void checkForLowInventorySendsBrewBeerEvent() {
        // given
        Beer beer = Beer.builder().id(UUID.randomUUID()).beerName("Pilgrim").minOnHand(12).build();
        given(beerRepository.findAll()).willReturn(List.of(beer));
        given(beerInventoryService.getOnhandInventory(beer.getId())).willReturn(1);

        // when
        brewingService.checkForLowInventory();

        // then
        then(jmsTemplate).should().convertAndSend(anyString(), any(BrewBeerEvent.class));
    }

    @Test
    void checkForLowInventoryDoesNothingWhenEnoughOnHand() {
        // given
        Beer beer = Beer.builder().id(UUID.randomUUID()).beerName("Pilgrim").minOnHand(12).build();
        given(beerRepository.findAll()).willReturn(List.of(beer));
        given(beerInventoryService.getOnhandInventory(beer.getId())).willReturn(24);

        // when
        brewingService.checkForLowInventory();

        // then
        then(jmsTemplate).should(never()).convertAndSend(anyString(), any(BrewBeerEvent.class));
    }

}
