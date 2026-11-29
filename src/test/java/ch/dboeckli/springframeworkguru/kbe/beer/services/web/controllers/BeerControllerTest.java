package ch.dboeckli.springframeworkguru.kbe.beer.services.web.controllers;

import ch.dboeckli.springframeworkguru.kbe.beer.services.bootstrap.DefaultBreweryLoader;
import ch.dboeckli.springframeworkguru.kbe.beer.services.services.beer.BeerService;
import ch.guru.springframework.kbe.lib.dto.BeerDto;
import ch.guru.springframework.kbe.lib.dto.BeerPagedList;
import ch.guru.springframework.kbe.lib.dto.BeerStyleEnum;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.ConstraintViolationException;
import jakarta.validation.Path;
import org.junit.jupiter.api.*;
import org.mockito.ArgumentCaptor;
import org.mockito.Captor;
import org.mockito.MockitoAnnotations;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import tools.jackson.databind.ObjectMapper;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.*;

import static com.atlassian.oai.validator.mockmvc.OpenApiValidationMatchers.openApi;
import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.collection.IsCollectionWithSize.hasSize;
import static org.hamcrest.core.Is.is;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.then;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.reset;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(BeerController.class)
@ActiveProfiles("test")
class BeerControllerTest {

    public static final String GALAXY_CAT = "Galaxy Cat";

    public static final String OAC_SPEC = "https://raw.githubusercontent.com/sfg-beer-works/brewery-api/master/spec/openapi.yaml";

    private static final String API_V1_BEER_BASE = "/api/v1/beer";

    @MockitoBean
    BeerService beerService;

    @Autowired
    MockMvc mockMvc;

    @Autowired
    ObjectMapper objectMapper;

    @Captor
    ArgumentCaptor<String> beerNameCaptor;

    @Captor
    ArgumentCaptor<BeerStyleEnum> beerStyleEnumCaptor;

    @Captor
    ArgumentCaptor<PageRequest> pageRequestCaptor;

    @Captor
    ArgumentCaptor<Boolean> showInventoryCaptor;

    BeerDto validBeer;

    BeerDto validReturnBeer;

    @BeforeEach
    void setUp() {
        MockitoAnnotations.openMocks(this);

        validBeer = BeerDto.builder()
            .beerName("Beer1")
            .beerStyle(BeerStyleEnum.PALE_ALE)
            .price(new BigDecimal("12.99"))
            .quantityOnHand(4)
            .upc(DefaultBreweryLoader.BEER_1_UPC)
            .build();

        validReturnBeer = BeerDto.builder()
            .id(UUID.randomUUID())
            .version(1)
            .beerName("Beer1")
            .beerStyle(BeerStyleEnum.PALE_ALE)
            .price(new BigDecimal("12.99"))
            .quantityOnHand(4)
            .upc(DefaultBreweryLoader.BEER_1_UPC)
            .createdDate(OffsetDateTime.now())
            .lastModifiedDate(OffsetDateTime.now())
            .build();
    }

    @AfterEach
    void tearDown() {
        reset(beerService);
    }

    @Test
    void getBeerById() throws Exception {
        // given
        given(beerService.findBeerById(any(UUID.class), anyBoolean())).willReturn(validReturnBeer);

        mockMvc.perform(get(API_V1_BEER_BASE + "/" + UUID.randomUUID()).accept(MediaType.APPLICATION_JSON))
            .andExpect(status().isOk())
            .andExpect(content().contentType(MediaType.APPLICATION_JSON))
            .andExpect(jsonPath("$.beerName", is("Beer1")))
            .andExpect(jsonPath("$.createdDate").isNotEmpty())
            .andExpect(openApi().isValid(OAC_SPEC));

    }

    @Test
    void getBeerByIdWithShowInventoryOnHand() throws Exception {
        // given
        given(beerService.findBeerById(any(UUID.class), anyBoolean())).willReturn(validReturnBeer);

        // when / then
        mockMvc
            .perform(get(API_V1_BEER_BASE + "/" + UUID.randomUUID()).param("showInventoryOnHand", "true")
                .accept(MediaType.APPLICATION_JSON))
            .andExpect(status().isOk())
            .andExpect(content().contentType(MediaType.APPLICATION_JSON))
            .andExpect(openApi().isValid(OAC_SPEC));

        then(beerService).should().findBeerById(any(UUID.class), eq(true));
    }

    @Nested
    class TestListOperations {

        BeerPagedList beerPagedList;

        @BeforeEach
        void setUp() {
            MockitoAnnotations.openMocks(this);

            List<BeerDto> beers = new ArrayList<>();
            beers.add(validBeer);
            beers.add(BeerDto.builder()
                .id(UUID.randomUUID())
                .version(1)
                .beerName("Beer4")
                .upc(DefaultBreweryLoader.BEER_1_UPC)
                .beerStyle(BeerStyleEnum.PALE_ALE)
                .price(new BigDecimal("12.99"))
                .quantityOnHand(66)
                .createdDate(OffsetDateTime.now())
                .lastModifiedDate(OffsetDateTime.now())
                .build());

            beerPagedList = new BeerPagedList(beers, PageRequest.of(1, 1), 2L);

            given(beerService.listBeers(beerNameCaptor.capture(), beerStyleEnumCaptor.capture(),
                    pageRequestCaptor.capture(), showInventoryCaptor.capture()))
                .willReturn(beerPagedList);
        }

        @Test
        void testNoParams() throws Exception {
            mockMvc.perform(get(API_V1_BEER_BASE).accept(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(content().contentType(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.content", hasSize(2)))
                .andExpect(openApi().isValid(OAC_SPEC));

            then(beerService).should().listBeers(isNull(), isNull(), any(PageRequest.class), anyBoolean());
            assertThat(pageRequestCaptor.getValue().getPageNumber()).isZero();
            assertThat(pageRequestCaptor.getValue().getPageSize()).isEqualTo(25);
        }

        @Test
        void testPageSizeParam() throws Exception {
            mockMvc.perform(get(API_V1_BEER_BASE).accept(MediaType.APPLICATION_JSON).param("pageSize", "200"))
                .andExpect(status().isOk())
                .andExpect(content().contentType(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.content", hasSize(2)))
                .andExpect(openApi().isValid(OAC_SPEC));

            then(beerService).should().listBeers(isNull(), isNull(), any(PageRequest.class), anyBoolean());
            assertThat(pageRequestCaptor.getValue().getPageNumber()).isZero();
            assertThat(pageRequestCaptor.getValue().getPageSize()).isEqualTo(200);
        }

        @Test
        void testPageParam() throws Exception {
            mockMvc
                .perform(get(API_V1_BEER_BASE).accept(MediaType.APPLICATION_JSON)
                    .param("pageNumber", "2")
                    .param("pageSize", "10"))
                .andExpect(status().isOk())
                .andExpect(content().contentType(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.content", hasSize(2)))
                .andExpect(openApi().isValid(OAC_SPEC));

            then(beerService).should().listBeers(isNull(), isNull(), any(PageRequest.class), anyBoolean());
            assertThat(pageRequestCaptor.getValue().getPageNumber()).isEqualTo(2);
            assertThat(pageRequestCaptor.getValue().getPageSize()).isEqualTo(10);
        }

        @Test
        void testPageNumberNegativeFallsBackToDefault() throws Exception {
            mockMvc.perform(get(API_V1_BEER_BASE).accept(MediaType.APPLICATION_JSON).param("pageNumber", "-1"))
                .andExpect(status().isOk())
                .andExpect(content().contentType(MediaType.APPLICATION_JSON))
                .andExpect(openApi().isValid(OAC_SPEC));

            then(beerService).should().listBeers(isNull(), isNull(), any(PageRequest.class), anyBoolean());
            assertThat(pageRequestCaptor.getValue().getPageNumber()).isZero();
        }

        @Test
        void testPageSizeZeroFallsBackToDefault() throws Exception {
            mockMvc.perform(get(API_V1_BEER_BASE).accept(MediaType.APPLICATION_JSON).param("pageSize", "0"))
                .andExpect(status().isOk())
                .andExpect(content().contentType(MediaType.APPLICATION_JSON))
                .andExpect(openApi().isValid(OAC_SPEC));

            then(beerService).should().listBeers(isNull(), isNull(), any(PageRequest.class), anyBoolean());
            assertThat(pageRequestCaptor.getValue().getPageSize()).isEqualTo(25);
        }

        @Test
        void testBeerNameParam() throws Exception {
            mockMvc.perform(get(API_V1_BEER_BASE).accept(MediaType.APPLICATION_JSON).param("beerName", GALAXY_CAT))
                .andExpect(status().isOk())
                .andExpect(content().contentType(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.content", hasSize(2)))
                .andExpect(openApi().isValid(OAC_SPEC));

            then(beerService).should().listBeers(anyString(), isNull(), any(PageRequest.class), anyBoolean());
            assertThat(pageRequestCaptor.getValue().getPageNumber()).isZero();
            assertThat(pageRequestCaptor.getValue().getPageSize()).isEqualTo(25);
            assertThat(beerNameCaptor.getValue()).isEqualToIgnoringCase(GALAXY_CAT);
        }

        @Test
        void testBeerStyle() throws Exception {
            mockMvc.perform(get(API_V1_BEER_BASE).accept(MediaType.APPLICATION_JSON).param("beerStyle", "IPA"))
                .andExpect(status().isOk())
                .andExpect(content().contentType(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.content", hasSize(2)))
                .andExpect(openApi().isValid(OAC_SPEC));

            then(beerService).should()
                .listBeers(isNull(), any(BeerStyleEnum.class), any(PageRequest.class), anyBoolean());
            assertThat(pageRequestCaptor.getValue().getPageNumber()).isZero();
            assertThat(pageRequestCaptor.getValue().getPageSize()).isEqualTo(25);
            assertThat(beerStyleEnumCaptor.getValue()).isEqualTo(BeerStyleEnum.IPA);
        }

    }

    @Nested
    class TestSaveOperations {

        @Test
        void testSaveNewBeer() throws Exception {
            // given
            BeerDto beerDto = validBeer;
            beerDto.setId(null);
            BeerDto savedDto = BeerDto.builder().id(UUID.randomUUID()).beerName("New Beer").build();
            String beerDtoJson = objectMapper.writeValueAsString(beerDto);

            given(beerService.saveBeer(any())).willReturn(savedDto);

            mockMvc.perform(post(API_V1_BEER_BASE).contentType(MediaType.APPLICATION_JSON).content(beerDtoJson))
                .andExpect(status().isCreated());
        }

        @Test
        void testSaveNewBeerBadRequest() throws Exception {
            // given
            BeerDto beerDto = validBeer;
            beerDto.setId(null);
            beerDto.setBeerName(null);
            String beerDtoJson = objectMapper.writeValueAsString(beerDto);

            BeerDto savedDto = BeerDto.builder().id(UUID.randomUUID()).build();

            given(beerService.saveBeer(any())).willReturn(savedDto);

            mockMvc.perform(post(API_V1_BEER_BASE).contentType(MediaType.APPLICATION_JSON).content(beerDtoJson))
                .andExpect(status().isBadRequest());

            verifyNoInteractions(beerService);
        }

    }

    @Nested
    class TestUpdateOperations {

        @Test
        void testUpdateBeer() throws Exception {
            // given
            BeerDto beerDto = validBeer;
            String beerDtoJson = objectMapper.writeValueAsString(beerDto);

            // when
            mockMvc
                .perform(put(API_V1_BEER_BASE + "/" + UUID.randomUUID()).contentType(MediaType.APPLICATION_JSON)
                    .content(beerDtoJson))
                .andExpect(status().isNoContent());

            then(beerService).should().updateBeer(any(), any());
        }

        @Test
        void testUpdateBeerBadRequest() throws Exception {
            // given
            BeerDto beerDto = validBeer;
            beerDto.setUpc(null);
            String beerDtoJson = objectMapper.writeValueAsString(beerDto);

            // when
            mockMvc
                .perform(put(API_V1_BEER_BASE + "/" + validBeer.getId()).contentType(MediaType.APPLICATION_JSON)
                    .content(beerDtoJson))
                .andExpect(status().isBadRequest());

            verifyNoInteractions(beerService);
        }

    }

    @Test
    void getBeerByUpc() throws Exception {
        // given
        given(beerService.findBeerByUpc(anyString())).willReturn(validReturnBeer);

        // when / then
        mockMvc.perform(get("/api/v1/beerUpc/" + validReturnBeer.getUpc()).accept(MediaType.APPLICATION_JSON))
            .andExpect(status().isOk())
            .andExpect(content().contentType(MediaType.APPLICATION_JSON))
            .andExpect(jsonPath("$.beerName", is("Beer1")))
            .andExpect(openApi().isValid(OAC_SPEC));

        then(beerService).should().findBeerByUpc(validReturnBeer.getUpc());
    }

    @Test
    void deleteBeer() throws Exception {
        // when / then
        mockMvc.perform(delete(API_V1_BEER_BASE + "/" + UUID.randomUUID())).andExpect(status().isNoContent());

        then(beerService).should().deleteById(any(UUID.class));
    }

    @Test
    void badRequestHandler_returnsConstraintViolations() throws Exception {
        // given: ConstraintViolationException simulieren
        ConstraintViolation<?> violation = mock(ConstraintViolation.class);
        Path path = mock(Path.class);

        given(path.toString()).willReturn("beerName");
        given(violation.getPropertyPath()).willReturn(path);
        given(violation.getMessage()).willReturn("must not be null");

        Set<ConstraintViolation<?>> violations = Collections.singleton(violation);
        ConstraintViolationException exception = new ConstraintViolationException(violations);

        given(beerService.findBeerByUpc("bad-upc")).willThrow(exception);

        // when / then
        mockMvc.perform(get("/api/v1/beerUpc/bad-upc").accept(MediaType.APPLICATION_JSON))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$[0]", is("beerName : must not be null")));
    }

}
