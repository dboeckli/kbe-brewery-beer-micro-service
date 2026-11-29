package ch.dboeckli.springframeworkguru.kbe.beer.services.web.mappers;

import org.junit.jupiter.api.Test;

import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;

import static org.assertj.core.api.Assertions.assertThat;

class DateMapperTest {

    private final DateMapper dateMapper = new DateMapper();

    @Test
    void asOffsetDateTimeWithTimestamp() {
        // given
        LocalDateTime localDateTime = LocalDateTime.of(2024, 5, 17, 10, 30, 45, 123_000_000);
        Timestamp timestamp = Timestamp.valueOf(localDateTime);

        // when
        OffsetDateTime offsetDateTime = dateMapper.asOffsetDateTime(timestamp);

        // then
        assertThat(offsetDateTime).isNotNull();
        assertThat(offsetDateTime.getOffset()).isEqualTo(ZoneOffset.UTC);
        assertThat(offsetDateTime.toLocalDateTime()).isEqualTo(localDateTime);
    }

    @Test
    void asOffsetDateTimeWithNull() {
        assertThat(dateMapper.asOffsetDateTime(null)).isNull();
    }

    @Test
    void asTimestampWithOffsetDateTime() {
        // given
        OffsetDateTime offsetDateTime = OffsetDateTime.of(2024, 5, 17, 10, 30, 45, 123_000_000, ZoneOffset.UTC);

        // when
        Timestamp timestamp = dateMapper.asTimestamp(offsetDateTime);

        // then
        assertThat(timestamp).isNotNull();
        assertThat(timestamp.toLocalDateTime()).isEqualTo(offsetDateTime.toLocalDateTime());
    }

    @Test
    void asTimestampWithNull() {
        assertThat(dateMapper.asTimestamp(null)).isNull();
    }

}
