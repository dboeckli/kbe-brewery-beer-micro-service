package ch.dboeckli.springframeworkguru.kbe.beer.services.web.controllers;

import ch.guru.springframework.kbe.lib.dto.BeerDto;
import ch.guru.springframework.kbe.lib.dto.BeerPagedList;
import ch.guru.springframework.kbe.lib.dto.BeerStyleEnum;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.client.RestTestClient;

import java.net.URI;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
public class BeerControllerIT {

    private static final String API_V1_BEER_BASE = "/api/v1/beer";

    @LocalServerPort
    private Integer port;

    private RestTestClient restTestClient;

    @BeforeEach
    void setUp() {
        restTestClient = RestTestClient.bindToServer().baseUrl("http://localhost:" + port).build();
    }

    @Test
    void testGetBeers() {
        BeerPagedList pagedList = restTestClient.get()
            .uri(API_V1_BEER_BASE)
            .exchange()
            .expectStatus()
            .isOk()
            .expectBody(BeerPagedList.class)
            .returnResult()
            .getResponseBody();

        assertThat(pagedList).isNotNull();
        assertThat(pagedList.getContent()).hasSize(9);

        pagedList.getContent().forEach(beerDto -> {
            BeerDto fetchedBeerDto = restTestClient.get()
                .uri(API_V1_BEER_BASE + "/" + beerDto.getId().toString())
                .exchange()
                .expectStatus()
                .isOk()
                .expectBody(BeerDto.class)
                .returnResult()
                .getResponseBody();
            assertThat(fetchedBeerDto).isNotNull();
            assertThat(beerDto.getId()).isEqualByComparingTo(fetchedBeerDto.getId());
        });
    }

    @Test
    void testListBeersWithInventoryOnHand() {
        BeerPagedList pagedList = restTestClient.get()
            .uri(uriBuilder -> uriBuilder.path(API_V1_BEER_BASE).queryParam("showInventoryOnHand", "true").build())
            .exchange()
            .expectStatus()
            .isOk()
            .expectBody(BeerPagedList.class)
            .returnResult()
            .getResponseBody();

        assertThat(pagedList).isNotNull();
        assertThat(pagedList.getContent()).isNotEmpty();
        assertThat(pagedList.getContent()).anyMatch(beerDto -> beerDto.getQuantityOnHand() != null);
    }

    @Test
    void testGetBeerByUpc() {
        BeerPagedList pagedList = restTestClient.get()
            .uri(API_V1_BEER_BASE)
            .exchange()
            .expectStatus()
            .isOk()
            .expectBody(BeerPagedList.class)
            .returnResult()
            .getResponseBody();

        assertThat(pagedList).isNotNull();
        BeerDto anyBeer = pagedList.getContent().getFirst();

        BeerDto fetchedBeer = restTestClient.get()
            .uri("/api/v1/beerUpc/" + anyBeer.getUpc())
            .exchange()
            .expectStatus()
            .isOk()
            .expectBody(BeerDto.class)
            .returnResult()
            .getResponseBody();

        assertThat(fetchedBeer).isNotNull();
        assertThat(fetchedBeer.getUpc()).isEqualTo(anyBeer.getUpc());
        assertThat(fetchedBeer.getId()).isEqualByComparingTo(anyBeer.getId());
    }

    @Test
    void testSaveNewBeer() {
        BeerDto newBeer = BeerDto.builder()
            .beerName("IT New Beer")
            .beerStyle(BeerStyleEnum.IPA)
            .price(new java.math.BigDecimal("9.99"))
            .quantityOnHand(10)
            .upc("IT-UPC-0001")
            .build();

        URI location = restTestClient.post()
            .uri(API_V1_BEER_BASE)
            .contentType(MediaType.APPLICATION_JSON)
            .body(newBeer)
            .exchange()
            .expectStatus()
            .isCreated()
            .expectHeader()
            .exists(HttpHeaders.LOCATION)
            .returnResult()
            .getResponseHeaders()
            .getLocation();

        assertThat(location).isNotNull();
    }

    @Test
    void testUpdateBeer() {
        UUID beerId = createBeerAndGetId("IT Update Beer", "IT-UPC-0002");

        BeerDto updateDto = BeerDto.builder()
            .beerName("IT Update Beer - Updated")
            .beerStyle(BeerStyleEnum.IPA)
            .price(new java.math.BigDecimal("11.99"))
            .quantityOnHand(12)
            .upc("IT-UPC-0002")
            .build();

        restTestClient.put()
            .uri(API_V1_BEER_BASE + "/" + beerId)
            .contentType(MediaType.APPLICATION_JSON)
            .body(updateDto)
            .exchange()
            .expectStatus()
            .isNoContent();
    }

    @Test
    void testDeleteBeer() {
        UUID beerId = createBeerAndGetId("IT Delete Beer", "IT-UPC-0003");

        restTestClient.delete().uri(API_V1_BEER_BASE + "/" + beerId).exchange().expectStatus().isNoContent();

        restTestClient.get().uri(API_V1_BEER_BASE + "/" + beerId).exchange().expectStatus().isNotFound();
    }

    @Test
    void testSaveNewBeerBadRequest() {
        BeerDto invalidBeer = BeerDto.builder()
            .beerStyle(BeerStyleEnum.IPA)
            .price(new java.math.BigDecimal("9.99"))
            .quantityOnHand(10)
            .upc(null)
            .build();

        restTestClient.post()
            .uri(API_V1_BEER_BASE)
            .contentType(MediaType.APPLICATION_JSON)
            .body(invalidBeer)
            .exchange()
            .expectStatus()
            .isBadRequest();
    }

    private UUID createBeerAndGetId(String beerName, String upc) {
        BeerDto newBeer = BeerDto.builder()
            .beerName(beerName)
            .beerStyle(BeerStyleEnum.IPA)
            .price(new java.math.BigDecimal("9.99"))
            .quantityOnHand(10)
            .upc(upc)
            .build();

        URI location = restTestClient.post()
            .uri(API_V1_BEER_BASE)
            .contentType(MediaType.APPLICATION_JSON)
            .body(newBeer)
            .exchange()
            .expectStatus()
            .isCreated()
            .returnResult()
            .getResponseHeaders()
            .getLocation();

        assertThat(location).isNotNull();

        String path = location.getPath();
        String idString = path.substring(path.lastIndexOf('/') + 1);

        return UUID.fromString(idString);
    }

}
